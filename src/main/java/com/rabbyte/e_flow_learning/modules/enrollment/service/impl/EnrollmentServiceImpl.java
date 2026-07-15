package com.rabbyte.e_flow_learning.modules.enrollment.service.impl;

import java.math.BigDecimal;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.rabbyte.e_flow_learning.modules.course.constant.CourseStatus;
import com.rabbyte.e_flow_learning.modules.course.domain.Course;
import com.rabbyte.e_flow_learning.modules.course.repository.CourseRepository;
import com.rabbyte.e_flow_learning.modules.enrollment.domain.Enrollment;
import com.rabbyte.e_flow_learning.modules.enrollment.dto.request.EnrollRequest;
import com.rabbyte.e_flow_learning.modules.enrollment.dto.response.EnrollmentResponse;
import com.rabbyte.e_flow_learning.modules.enrollment.mapper.EnrollmentMapper;
import com.rabbyte.e_flow_learning.modules.enrollment.repository.EnrollmentRepository;
import com.rabbyte.e_flow_learning.modules.enrollment.service.EnrollmentService;
import com.rabbyte.e_flow_learning.modules.user.constant.Role;
import com.rabbyte.e_flow_learning.modules.user.domain.User;
import com.rabbyte.e_flow_learning.shared.exception.DomainDataIntegrityException;
import com.rabbyte.e_flow_learning.shared.exception.DuplicateEnrollmentException;
import com.rabbyte.e_flow_learning.shared.exception.ForbiddenException;
import com.rabbyte.e_flow_learning.shared.exception.ResourceNotFoundException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class EnrollmentServiceImpl implements EnrollmentService {

    private final EnrollmentRepository enrollmentRepository;
    private final CourseRepository courseRepository;
    private final EnrollmentMapper enrollmentMapper;

    // Accepted risk: stale course-status read, see 'discuss/enrollment/enroll.stale-course-status-read.md
    @Override
    @Transactional
    public EnrollmentResponse enroll(EnrollRequest request, User currentUser) {
        log.debug("Processing enrollment for user: {} in course: {}", currentUser.getId(), request.courseId());

        // Defense in depth: ensure only STUDENT can enroll
        // This invariant ensures enrollment.getUser() is always STUDENT, allowing safe ownership checks elsewhere
        if (currentUser.getRole() != Role.STUDENT) {
            throw new ForbiddenException("Only students can enroll in courses");
        }

        // Re-check course exists and is PUBLISHED — do not trust the query layer
        Course course = courseRepository.findById(request.courseId())
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with id: " + request.courseId()));

        if (course.getStatus() != CourseStatus.PUBLISHED) {
            throw new ResourceNotFoundException("Course not found with id: " + request.courseId());
        }

        // Block instructor from self-enrolling
        if (course.getInstructor().getId().equals(currentUser.getId())) {
            throw new ForbiddenException("Instructor cannot enroll in their own course");
        }

        if (course.getPrice() == null) {
            log.error("Data integrity violation: published course {} has null price", course.getId());
            throw new DomainDataIntegrityException(
                    "Published course has null price — data integrity violation for course: " + course.getId());
        }
        BigDecimal price = course.getPrice();
        Enrollment enrollment = Enrollment.create(currentUser, course, price);

        try {
            Enrollment savedEnrollment = enrollmentRepository.saveAndFlush(enrollment);
            log.info("Enrollment created successfully: id={}, user={}, course={}, status={}",
                    savedEnrollment.getId(), currentUser.getId(), request.courseId(), savedEnrollment.getStatus());
            return enrollmentMapper.toEnrollmentResponse(savedEnrollment);
        } catch (DataIntegrityViolationException ex) {
            if (isDuplicateEnrollmentViolation(ex)) {
                log.warn("Duplicate enrollment attempt: user={}, course={}", currentUser.getId(), request.courseId());
                throw new DuplicateEnrollmentException(
                        "You already have an active or pending enrollment for this course");
            }
            log.error("Database integrity violation during enrollment save: user={}, course={}",
                    currentUser.getId(), request.courseId(), ex);
            throw ex;
        }
    }

    private boolean isDuplicateEnrollmentViolation(DataIntegrityViolationException ex) {
        Throwable rootCause = ex.getMostSpecificCause();
        return rootCause != null
                && rootCause.getMessage() != null
                && rootCause.getMessage().toLowerCase().contains("uq_enrollment_active_pending");
    }

    @Override
    public EnrollmentResponse getById(UUID id, User requester) {
        log.debug("Fetching enrollment: {} for requester: {}", id, requester.getId());

        Enrollment enrollment = enrollmentRepository.findByIdWithAssociations(id)
                .orElseThrow(() -> new ResourceNotFoundException("Enrollment not found with id: " + id));

        boolean isOwner = enrollment.getUser().getId().equals(requester.getId());
        boolean isAdmin = requester.getRole() == Role.ADMIN;

        // ADMIN bypasses ownership check
        if (!isAdmin && !isOwner) {
            throw new ResourceNotFoundException("Enrollment not found with id: " + id);
        }

        return enrollmentMapper.toEnrollmentResponse(enrollment);
    }

    @Override
    public Page<EnrollmentResponse> getMyEnrollments(User currentUser, Pageable pageable) {
        log.debug("Fetching enrollments for user: {} with pagination: {}", currentUser.getId(), pageable);
        Page<Enrollment> enrollments = enrollmentRepository.findAllByUserIdWithAssociations(currentUser.getId(), pageable);
        return enrollments.map(enrollmentMapper::toEnrollmentResponse);
    }

    @Override
    @Transactional
    public EnrollmentResponse cancel(UUID id, User requester) {
        log.debug("Cancelling enrollment: {} for user: {}", id, requester.getId());

        Enrollment enrollment = enrollmentRepository.findByIdWithAssociations(id)
                .orElseThrow(() -> new ResourceNotFoundException("Enrollment not found with id: " + id));

        boolean isOwner = enrollment.getUser().getId().equals(requester.getId());

        // Only owner can cancel
        if (!isOwner) {
            throw new ResourceNotFoundException("Enrollment not found with id: " + id);
        }

        enrollment.cancel();

        Enrollment updatedEnrollment = enrollmentRepository.save(enrollment);
        log.info("Enrollment cancelled: id={}, user={}", id, requester.getId());
        return enrollmentMapper.toEnrollmentResponse(updatedEnrollment);
    }
}
