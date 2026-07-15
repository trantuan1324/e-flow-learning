package com.rabbyte.e_flow_learning.modules.enrollment.service;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import com.rabbyte.e_flow_learning.modules.course.constant.CourseStatus;
import com.rabbyte.e_flow_learning.modules.course.domain.Course;
import com.rabbyte.e_flow_learning.modules.course.repository.CourseRepository;
import com.rabbyte.e_flow_learning.modules.enrollment.constant.EnrollmentStatus;
import com.rabbyte.e_flow_learning.modules.enrollment.domain.Enrollment;
import com.rabbyte.e_flow_learning.modules.enrollment.dto.request.EnrollRequest;
import com.rabbyte.e_flow_learning.modules.enrollment.dto.response.EnrollmentResponse;
import com.rabbyte.e_flow_learning.modules.enrollment.mapper.EnrollmentMapper;
import com.rabbyte.e_flow_learning.modules.enrollment.repository.EnrollmentRepository;
import com.rabbyte.e_flow_learning.modules.enrollment.service.impl.EnrollmentServiceImpl;
import com.rabbyte.e_flow_learning.modules.user.constant.Role;
import com.rabbyte.e_flow_learning.modules.user.domain.User;
import com.rabbyte.e_flow_learning.shared.exception.DuplicateEnrollmentException;
import com.rabbyte.e_flow_learning.shared.exception.ForbiddenException;
import com.rabbyte.e_flow_learning.shared.exception.InvalidEnrollmentStateException;
import com.rabbyte.e_flow_learning.shared.exception.ResourceNotFoundException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("EnrollmentService Unit Tests")
class EnrollmentServiceTest {

    @Mock
    private EnrollmentRepository enrollmentRepository;

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private EnrollmentMapper enrollmentMapper;

    @Captor
    private ArgumentCaptor<Enrollment> enrollmentCaptor;

    @InjectMocks
    private EnrollmentServiceImpl enrollmentService;

    // Common setup variables
    private User student;
    private User otherStudent;
    private User instructor;
    private User admin;
    private Course course;
    private UUID courseId;
    private UUID enrollmentId;

    @BeforeEach
    void setUp() {
        student = new User();
        student.setId(UUID.randomUUID());
        student.setEmail("student@example.com");
        student.setRole(Role.STUDENT);

        otherStudent = new User();
        otherStudent.setId(UUID.randomUUID());
        otherStudent.setEmail("other@example.com");
        otherStudent.setRole(Role.STUDENT);

        instructor = new User();
        instructor.setId(UUID.randomUUID());
        instructor.setEmail("instructor@example.com");
        instructor.setRole(Role.INSTRUCTOR);

        admin = new User();
        admin.setId(UUID.randomUUID());
        admin.setEmail("admin@example.com");
        admin.setRole(Role.ADMIN);

        courseId = UUID.randomUUID();
        course = Course.builder()
                .id(courseId)
                .title("Java Programming")
                .status(CourseStatus.PUBLISHED)
                .instructor(instructor)
                .price(BigDecimal.valueOf(99.99))
                .build();

        enrollmentId = UUID.randomUUID();
    }

    /**
     * Creates an Enrollment in PENDING_PAYMENT status.
     */
    private Enrollment createPendingEnrollment() {
        return Enrollment.create(student, course, BigDecimal.valueOf(49.99));
    }

    /**
     * Creates an Enrollment in ACTIVE status.
     */
    private Enrollment createActiveEnrollment() {
        return Enrollment.create(student, course, BigDecimal.ZERO);
    }

    /**
     * Creates an Enrollment already in CANCELLED status.
     */
    private Enrollment createCancelledEnrollment() {
        Enrollment enrollment = createActiveEnrollment();
        enrollment.cancel();
        return enrollment;
    }

    /**
     * Creates an Enrollment already in COMPLETED status.
     */
    private Enrollment createCompletedEnrollment() {
        Enrollment enrollment = createActiveEnrollment();
        enrollment.complete();
        return enrollment;
    }

    // ========================================================================
    // enroll() tests
    // ========================================================================
    @Nested
    @DisplayName("enroll() tests")
    class EnrollTests {

        @Test
        @DisplayName("Case 1: Should throw ResourceNotFoundException when course does not exist")
        void enroll_courseNotFound_throwsResourceNotFound() {
            // Given
            UUID nonExistentCourseId = UUID.randomUUID();
            EnrollRequest request = new EnrollRequest(nonExistentCourseId);
            when(courseRepository.findById(nonExistentCourseId)).thenReturn(Optional.empty());

            // When & Then
            ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                    () -> enrollmentService.enroll(request, student));
            assertTrue(ex.getMessage().contains(nonExistentCourseId.toString()));
            verify(enrollmentRepository, never()).saveAndFlush(any());
        }

        @Test
        @DisplayName("Case 2: Should throw ResourceNotFoundException when course is DRAFT")
        void enroll_courseDraft_throwsResourceNotFound() {
            // Given
            course = Course.builder()
                    .id(courseId)
                    .title("Java Programming")
                    .status(CourseStatus.DRAFT)
                    .instructor(instructor)
                    .price(BigDecimal.valueOf(99.99))
                    .build();
            EnrollRequest request = new EnrollRequest(courseId);
            when(courseRepository.findById(courseId)).thenReturn(Optional.of(course));

            // When & Then
            ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                    () -> enrollmentService.enroll(request, student));
            assertTrue(ex.getMessage().contains(courseId.toString()));
            verify(enrollmentRepository, never()).saveAndFlush(any());
        }

        @Test
        @DisplayName("Case 3: Should throw ResourceNotFoundException when course is ARCHIVED")
        void enroll_courseArchived_throwsResourceNotFound() {
            // Given
            course = Course.builder()
                    .id(courseId)
                    .title("Java Programming")
                    .status(CourseStatus.ARCHIVED)
                    .instructor(instructor)
                    .price(BigDecimal.valueOf(99.99))
                    .build();
            EnrollRequest request = new EnrollRequest(courseId);
            when(courseRepository.findById(courseId)).thenReturn(Optional.of(course));

            // When & Then
            assertThrows(ResourceNotFoundException.class,
                    () -> enrollmentService.enroll(request, student));
            verify(enrollmentRepository, never()).saveAndFlush(any());
        }

        @Test
        @DisplayName("Case 4: Should throw ForbiddenException when instructor self-enrolls")
        void enroll_instructorSelfEnroll_throwsForbidden() {
            // Given
            instructor.setRole(Role.STUDENT);
            EnrollRequest request = new EnrollRequest(courseId);
            when(courseRepository.findById(courseId)).thenReturn(Optional.of(course));

            // When & Then
            ForbiddenException ex = assertThrows(ForbiddenException.class,
                    () -> enrollmentService.enroll(request, instructor));
            assertTrue(ex.getMessage().contains("Instructor cannot enroll"));
            verify(enrollmentRepository, never()).saveAndFlush(any());
        }

        @Test
        @DisplayName("Case 5: Should throw DomainDataIntegrityException when published course has null price")
        void enroll_publishedCourseNullPrice_throwsDomainDataIntegrityException() {
            // Given
            course = Course.builder()
                    .id(courseId)
                    .title("Java Programming")
                    .status(CourseStatus.DRAFT)
                    .instructor(instructor)
                    .price(null)
                    .build();
            org.springframework.test.util.ReflectionTestUtils.setField(course, "status", CourseStatus.PUBLISHED);
            EnrollRequest request = new EnrollRequest(courseId);
            when(courseRepository.findById(courseId)).thenReturn(Optional.of(course));

            // When & Then
            com.rabbyte.e_flow_learning.shared.exception.DomainDataIntegrityException ex = assertThrows(
                    com.rabbyte.e_flow_learning.shared.exception.DomainDataIntegrityException.class,
                    () -> enrollmentService.enroll(request, student));
            assertTrue(ex.getMessage().contains("null price"));
            assertTrue(ex.getMessage().contains("data integrity violation"));
            verify(enrollmentRepository, never()).saveAndFlush(any());
        }

        @Test
        @DisplayName("Case 6: Free course — should create enrollment with ACTIVE status and set activatedAt")
        void enroll_freeCourse_createsActiveEnrollment() {
            // Given
            course.updateDetails(course.getTitle(), course.getDescription(), course.getThumbnailUrl(), BigDecimal.ZERO);
            EnrollRequest request = new EnrollRequest(courseId);
            when(courseRepository.findById(courseId)).thenReturn(Optional.of(course));
            when(enrollmentRepository.saveAndFlush(any(Enrollment.class))).thenAnswer(invocation -> invocation.getArgument(0));
            when(enrollmentMapper.toEnrollmentResponse(any(Enrollment.class))).thenReturn(mock(EnrollmentResponse.class));

            // When
            enrollmentService.enroll(request, student);

            // Then
            verify(enrollmentRepository).saveAndFlush(enrollmentCaptor.capture());
            Enrollment captured = enrollmentCaptor.getValue();

            assertEquals(EnrollmentStatus.ACTIVE, captured.getStatus());
            assertEquals(BigDecimal.ZERO, captured.getPriceAtEnroll());
            assertNotNull(captured.getEnrolledAt());
            assertNotNull(captured.getActivatedAt(), "activatedAt must be set for free courses");
            assertSame(student, captured.getUser());
            assertSame(course, captured.getCourse());
        }

        @Test
        @DisplayName("Case 7: Paid course — should create enrollment with PENDING_PAYMENT status, activatedAt is null")
        void enroll_paidCourse_createsPendingPaymentEnrollment() {
            // Given
            BigDecimal coursePrice = BigDecimal.valueOf(99.99);
            course.updateDetails(course.getTitle(), course.getDescription(), course.getThumbnailUrl(), coursePrice);
            EnrollRequest request = new EnrollRequest(courseId);
            when(courseRepository.findById(courseId)).thenReturn(Optional.of(course));
            when(enrollmentRepository.saveAndFlush(any(Enrollment.class))).thenAnswer(invocation -> invocation.getArgument(0));
            when(enrollmentMapper.toEnrollmentResponse(any(Enrollment.class))).thenReturn(mock(EnrollmentResponse.class));

            // When
            enrollmentService.enroll(request, student);

            // Then
            verify(enrollmentRepository).saveAndFlush(enrollmentCaptor.capture());
            Enrollment captured = enrollmentCaptor.getValue();

            assertEquals(EnrollmentStatus.PENDING_PAYMENT, captured.getStatus());
            assertEquals(0, coursePrice.compareTo(captured.getPriceAtEnroll()));
            assertNotNull(captured.getEnrolledAt());
            assertNull(captured.getActivatedAt(), "activatedAt must be null for paid courses");
            assertSame(student, captured.getUser());
            assertSame(course, captured.getCourse());
        }

        @Test
        @DisplayName("Case 8: Should throw DuplicateEnrollmentException when DB unique index is violated")
        void enroll_duplicateEnrollment_throwsDuplicateEnrollmentException() {
            // course uses default PUBLISHED status and price from setUp()
            // Given
            EnrollRequest request = new EnrollRequest(courseId);
            when(courseRepository.findById(courseId)).thenReturn(Optional.of(course));
            when(enrollmentRepository.saveAndFlush(any(Enrollment.class)))
                    .thenThrow(new DataIntegrityViolationException("ERROR: duplicate key value violates unique constraint \"uq_enrollment_active_pending\""));

            // When & Then
            DuplicateEnrollmentException ex = assertThrows(DuplicateEnrollmentException.class,
                    () -> enrollmentService.enroll(request, student));
            assertTrue(ex.getMessage().contains("active or pending enrollment"));
        }

        @Test
        @DisplayName("Case 8b: Should rethrow DataIntegrityViolationException when non-duplicate constraint is violated")
        void enroll_otherDataIntegrityViolation_rethrowsOriginalException() {
            // Given
            EnrollRequest request = new EnrollRequest(courseId);
            when(courseRepository.findById(courseId)).thenReturn(Optional.of(course));
            DataIntegrityViolationException originalException = new DataIntegrityViolationException("violates foreign key constraint \"fk_enrollments_user_id\"");
            when(enrollmentRepository.saveAndFlush(any(Enrollment.class))).thenThrow(originalException);

            // When & Then
            DataIntegrityViolationException ex = assertThrows(DataIntegrityViolationException.class,
                    () -> enrollmentService.enroll(request, student));
            assertSame(originalException, ex);
        }

        @Test
        @DisplayName("Case 9: Price '0.00' (scale=2) should be treated as free — compareTo not equals")
        void enroll_priceZeroWithScale_treatedAsFree() {
            // Given
            course.updateDetails(course.getTitle(), course.getDescription(), course.getThumbnailUrl(), new BigDecimal("0.00"));
            EnrollRequest request = new EnrollRequest(courseId);
            when(courseRepository.findById(courseId)).thenReturn(Optional.of(course));
            when(enrollmentRepository.saveAndFlush(any(Enrollment.class))).thenAnswer(invocation -> invocation.getArgument(0));
            when(enrollmentMapper.toEnrollmentResponse(any(Enrollment.class))).thenReturn(mock(EnrollmentResponse.class));

            // When
            enrollmentService.enroll(request, student);

            // Then
            verify(enrollmentRepository).saveAndFlush(enrollmentCaptor.capture());
            Enrollment captured = enrollmentCaptor.getValue();
            assertEquals(EnrollmentStatus.ACTIVE, captured.getStatus());
            assertNotNull(captured.getActivatedAt());
        }

        @Test
        @DisplayName("Case 10: Very small positive price (0.01) should be treated as paid — not free")
        void enroll_priceSmallPositive_treatedAsPaid() {
            // Given
            course.updateDetails(course.getTitle(), course.getDescription(), course.getThumbnailUrl(), new BigDecimal("0.01"));
            EnrollRequest request = new EnrollRequest(courseId);
            when(courseRepository.findById(courseId)).thenReturn(Optional.of(course));
            when(enrollmentRepository.saveAndFlush(any(Enrollment.class))).thenAnswer(invocation -> invocation.getArgument(0));
            when(enrollmentMapper.toEnrollmentResponse(any(Enrollment.class))).thenReturn(mock(EnrollmentResponse.class));

            // When
            enrollmentService.enroll(request, student);

            // Then
            verify(enrollmentRepository).saveAndFlush(enrollmentCaptor.capture());
            Enrollment captured = enrollmentCaptor.getValue();
            assertEquals(EnrollmentStatus.PENDING_PAYMENT, captured.getStatus());
            assertNull(captured.getActivatedAt());
            assertEquals(0, new BigDecimal("0.01").compareTo(captured.getPriceAtEnroll()));
        }
    }

    // ========================================================================
    // getById() tests
    // ========================================================================
    @Nested
    @DisplayName("getById() tests")
    class GetByIdTests {

        @Test
        @DisplayName("Case 11: Should throw ResourceNotFoundException when enrollment does not exist")
        void getById_notFound_throwsResourceNotFound() {
            // Given
            UUID nonExistentId = UUID.randomUUID();
            when(enrollmentRepository.findByIdWithAssociations(nonExistentId)).thenReturn(Optional.empty());

            // When & Then
            ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                    () -> enrollmentService.getById(nonExistentId, student));
            assertTrue(ex.getMessage().contains(nonExistentId.toString()));
        }

        @Test
        @DisplayName("Case 12: Owner can view their own enrollment")
        void getById_owner_returnsEnrollment() {
            // Given
            Enrollment enrollment = createActiveEnrollment();
            when(enrollmentRepository.findByIdWithAssociations(enrollmentId)).thenReturn(Optional.of(enrollment));
            EnrollmentResponse mockResponse = mock(EnrollmentResponse.class);
            when(enrollmentMapper.toEnrollmentResponse(enrollment)).thenReturn(mockResponse);

            // When
            EnrollmentResponse result = enrollmentService.getById(enrollmentId, student);

            // Then
            assertSame(mockResponse, result);
            verify(enrollmentMapper).toEnrollmentResponse(enrollment);
        }

        @Test
        @DisplayName("Case 13: Non-owner, non-admin gets 404 — prevents data leak")
        void getById_nonOwnerNonAdmin_throwsResourceNotFound() {
            // Given
            Enrollment enrollment = createActiveEnrollment();
            when(enrollmentRepository.findByIdWithAssociations(enrollmentId)).thenReturn(Optional.of(enrollment));

            // When & Then
            ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                    () -> enrollmentService.getById(enrollmentId, otherStudent));
            assertTrue(ex.getMessage().contains(enrollmentId.toString()));
            verify(enrollmentMapper, never()).toEnrollmentResponse(any());
        }

        @Test
        @DisplayName("Case 14: ADMIN bypasses ownership check — can view any enrollment")
        void getById_admin_bypassesOwnershipCheck() {
            // Given
            Enrollment enrollment = createActiveEnrollment();
            when(enrollmentRepository.findByIdWithAssociations(enrollmentId)).thenReturn(Optional.of(enrollment));
            EnrollmentResponse mockResponse = mock(EnrollmentResponse.class);
            when(enrollmentMapper.toEnrollmentResponse(enrollment)).thenReturn(mockResponse);

            // When
            EnrollmentResponse result = enrollmentService.getById(enrollmentId, admin);

            // Then
            assertSame(mockResponse, result);
            verify(enrollmentMapper).toEnrollmentResponse(enrollment);
        }
    }

    // ========================================================================
    // cancel() tests
    // ========================================================================
    @Nested
    @DisplayName("cancel() tests")
    class CancelTests {

        @Test
        @DisplayName("Case 15: Should throw ResourceNotFoundException when enrollment does not exist")
        void cancel_notFound_throwsResourceNotFound() {
            // Given
            UUID nonExistentId = UUID.randomUUID();
            when(enrollmentRepository.findByIdWithAssociations(nonExistentId)).thenReturn(Optional.empty());

            // When & Then
            assertThrows(ResourceNotFoundException.class,
                    () -> enrollmentService.cancel(nonExistentId, student));
            verify(enrollmentRepository, never()).save(any());
        }

        @Test
        @DisplayName("Case 16: Non-owner gets 404 — ownership required to cancel")
        void cancel_nonOwner_throwsResourceNotFound() {
            // Given
            Enrollment enrollment = createActiveEnrollment();
            when(enrollmentRepository.findByIdWithAssociations(enrollmentId)).thenReturn(Optional.of(enrollment));

            // When & Then
            ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                    () -> enrollmentService.cancel(enrollmentId, otherStudent));
            assertTrue(ex.getMessage().contains(enrollmentId.toString()));
            verify(enrollmentRepository, never()).save(any());
        }

        @Test
        @DisplayName("Case 17: Cancel from ACTIVE — should succeed, set status=CANCELLED and cancelledAt")
        void cancel_fromActive_succeeds() {
            // Given
            Enrollment enrollment = createActiveEnrollment();
            when(enrollmentRepository.findByIdWithAssociations(enrollmentId)).thenReturn(Optional.of(enrollment));
            when(enrollmentRepository.save(any(Enrollment.class))).thenAnswer(invocation -> invocation.getArgument(0));
            when(enrollmentMapper.toEnrollmentResponse(any(Enrollment.class))).thenReturn(mock(EnrollmentResponse.class));

            // When
            enrollmentService.cancel(enrollmentId, student);

            // Then
            verify(enrollmentRepository).save(enrollmentCaptor.capture());
            Enrollment captured = enrollmentCaptor.getValue();

            assertEquals(EnrollmentStatus.CANCELLED, captured.getStatus());
            assertNotNull(captured.getCancelledAt());
        }

        @Test
        @DisplayName("Case 18: Cancel from PENDING_PAYMENT — should succeed, set status=CANCELLED and cancelledAt")
        void cancel_fromPendingPayment_succeeds() {
            // Given
            Enrollment enrollment = createPendingEnrollment();
            when(enrollmentRepository.findByIdWithAssociations(enrollmentId)).thenReturn(Optional.of(enrollment));
            when(enrollmentRepository.save(any(Enrollment.class))).thenAnswer(invocation -> invocation.getArgument(0));
            when(enrollmentMapper.toEnrollmentResponse(any(Enrollment.class))).thenReturn(mock(EnrollmentResponse.class));

            // When
            enrollmentService.cancel(enrollmentId, student);

            // Then
            verify(enrollmentRepository).save(enrollmentCaptor.capture());
            Enrollment captured = enrollmentCaptor.getValue();

            assertEquals(EnrollmentStatus.CANCELLED, captured.getStatus());
            assertNotNull(captured.getCancelledAt());
        }

        @Test
        @DisplayName("Case 19: Cancel from CANCELLED — should throw InvalidEnrollmentStateException")
        void cancel_fromCancelled_throwsInvalidState() {
            // Given
            Enrollment enrollment = createCancelledEnrollment();
            when(enrollmentRepository.findByIdWithAssociations(enrollmentId)).thenReturn(Optional.of(enrollment));

            // When & Then
            InvalidEnrollmentStateException ex = assertThrows(InvalidEnrollmentStateException.class,
                    () -> enrollmentService.cancel(enrollmentId, student));
            assertTrue(ex.getMessage().contains("CANCELLED"));
            verify(enrollmentRepository, never()).save(any());
        }

        @Test
        @DisplayName("Case 20: Cancel from COMPLETED — should throw InvalidEnrollmentStateException")
        void cancel_fromCompleted_throwsInvalidState() {
            // Given
            Enrollment enrollment = createCompletedEnrollment();
            when(enrollmentRepository.findByIdWithAssociations(enrollmentId)).thenReturn(Optional.of(enrollment));

            // When & Then
            InvalidEnrollmentStateException ex = assertThrows(InvalidEnrollmentStateException.class,
                    () -> enrollmentService.cancel(enrollmentId, student));
            assertTrue(ex.getMessage().contains("COMPLETED"));
            verify(enrollmentRepository, never()).save(any());
        }

        @Test
        @DisplayName("Case 21: ADMIN cannot bypass ownership when cancelling — only owner allowed")
        void cancel_adminNonOwner_throwsResourceNotFound() {
            // Given
            Enrollment enrollment = createActiveEnrollment();
            when(enrollmentRepository.findByIdWithAssociations(enrollmentId)).thenReturn(Optional.of(enrollment));

            // When & Then
            assertThrows(ResourceNotFoundException.class,
                () -> enrollmentService.cancel(enrollmentId, admin));
            verify(enrollmentRepository, never()).save(any());
        }
    }
}
