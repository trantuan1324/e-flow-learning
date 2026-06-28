package com.rabbyte.e_flow_learning.modules.course.service.impl;

import java.math.BigDecimal;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.rabbyte.e_flow_learning.modules.course.constant.CourseStatus;
import com.rabbyte.e_flow_learning.modules.course.domain.Course;
import com.rabbyte.e_flow_learning.modules.course.dto.request.CreateCourseRequest;
import com.rabbyte.e_flow_learning.modules.course.dto.request.UpdateCourseRequest;
import com.rabbyte.e_flow_learning.modules.course.dto.response.CourseResponse;
import com.rabbyte.e_flow_learning.modules.course.mapper.CourseMapper;
import com.rabbyte.e_flow_learning.modules.course.repository.CourseRepository;
import com.rabbyte.e_flow_learning.modules.course.service.CourseService;
import com.rabbyte.e_flow_learning.modules.user.constant.Role;
import com.rabbyte.e_flow_learning.modules.user.domain.User;
import com.rabbyte.e_flow_learning.shared.exception.ConflictException;
import com.rabbyte.e_flow_learning.shared.exception.ForbiddenException;
import com.rabbyte.e_flow_learning.shared.exception.ResourceNotFoundException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class CourseServiceImpl implements CourseService {

    private final CourseRepository courseRepository;
    private final CourseMapper courseMapper;

    @Override
    @Transactional
    public CourseResponse createCourse(CreateCourseRequest request, User currentUser) {
        log.debug("Creating course with title: {} for instructor: {}", request.title(), currentUser.getEmail());

        Course course = new Course();
        course.setTitle(request.title());
        course.setDescription(request.description());
        course.setThumbnailUrl(request.thumbnailUrl());
        course.setPrice(request.price());
        course.setStatus(CourseStatus.DRAFT);
        course.setInstructor(currentUser);

        Course savedCourse = courseRepository.save(course);
        return courseMapper.toCourseResponse(savedCourse);
    }

    @Override
    @Transactional
    public CourseResponse updateCourse(UUID id, UpdateCourseRequest request, User currentUser) {
        log.debug("Updating course with ID: {} for user: {}", id, currentUser.getEmail());
        
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with id: " + id));

        checkOwnershipNonPublishedCourse(course, currentUser);

        if (course.getStatus() != CourseStatus.DRAFT) {
            throw new ConflictException("Course must be in DRAFT status to be updated");
        }

        course.setTitle(request.title());
        course.setDescription(request.description());
        course.setThumbnailUrl(request.thumbnailUrl());
        course.setPrice(request.price());

        Course updatedCourse = courseRepository.save(course);
        return courseMapper.toCourseResponse(updatedCourse);
    }

    @Override
    @Transactional
    public void deleteCourse(UUID id, User currentUser) {
        log.debug("Deleting course with ID: {} for user: {}", id, currentUser.getEmail());

        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with id: " + id));

        checkOwnershipNonPublishedCourse(course, currentUser);

        if (course.getStatus() != CourseStatus.DRAFT) {
            throw new ConflictException("Course must be in DRAFT status to be deleted");
        }

        

        courseRepository.delete(course);
    }

    @Override
    @Transactional
    public CourseResponse publishCourse(UUID id, User currentUser) {
        log.debug("Publishing course with ID: {} for user: {}", id, currentUser.getEmail());

        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with id: " + id));

        checkOwnershipNonPublishedCourse(course, currentUser);

        if (course.getStatus() != CourseStatus.DRAFT) {
            throw new ConflictException("Course must be in DRAFT status to be published");
        }

        course.setStatus(CourseStatus.PUBLISHED);
        Course updatedCourse = courseRepository.save(course);
        return courseMapper.toCourseResponse(updatedCourse);
    }

    @Override
    @Transactional
    public CourseResponse archiveCourse(UUID id, User currentUser) {
        log.debug("Archiving course with ID: {} for user: {}", id, currentUser.getEmail());

        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with id: " + id));

        // Archive accepts owner OR admin
        if (!course.getInstructor().getId().equals(currentUser.getId()) && currentUser.getRole() != Role.ADMIN) {
            throw new ForbiddenException("You do not have permission to archive this course");
        }

        if (course.getStatus() != CourseStatus.PUBLISHED) {
            throw new ConflictException("Course must be in PUBLISHED status to be archived");
        }

        course.setStatus(CourseStatus.ARCHIVED);
        Course updatedCourse = courseRepository.save(course);
        return courseMapper.toCourseResponse(updatedCourse);
    }

    @Override
    public CourseResponse getCourseById(UUID id, User currentUser) {
        log.debug("Fetching course details for ID: {}", id);

        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with id: " + id));

        if (course.getStatus() != CourseStatus.PUBLISHED) {
            if (currentUser == null) {
                throw new ResourceNotFoundException("Course not found with id: " + id);
            }
            if (!course.getInstructor().getId().equals(currentUser.getId()) && currentUser.getRole() != Role.ADMIN) {
                throw new ResourceNotFoundException("Course not found with id: " + id);
            }
        }

        return courseMapper.toCourseResponse(course);
    }

    @Override
    public Page<CourseResponse> getPublishedCourses(Pageable pageable) {
        log.debug("Fetching published courses with pagination: {}", pageable);
        return courseRepository.findAllByStatus(CourseStatus.PUBLISHED, pageable)
                .map(courseMapper::toCourseResponse);
    }

    @Override
    public Page<CourseResponse> getInstructorCourses(Pageable pageable, User currentUser) {
        log.debug("Fetching courses for instructor: {} with pagination: {}", currentUser.getEmail(), pageable);
        return courseRepository.findAllByInstructorId(currentUser.getId(), pageable)
                .map(courseMapper::toCourseResponse);
    }

    private void checkOwnershipNonPublishedCourse(Course course, User currentUser) {
        if (!course.getInstructor().getId().equals(currentUser.getId())) {
            throw new ResourceNotFoundException("Course not found with id: " + course.getId());
        }
    }
}
