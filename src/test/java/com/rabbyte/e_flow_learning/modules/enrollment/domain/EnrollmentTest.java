package com.rabbyte.e_flow_learning.modules.enrollment.domain;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.rabbyte.e_flow_learning.modules.course.domain.Course;
import com.rabbyte.e_flow_learning.modules.enrollment.constant.EnrollmentStatus;
import com.rabbyte.e_flow_learning.modules.user.domain.User;
import com.rabbyte.e_flow_learning.shared.exception.BusinessRuleViolationException;

class EnrollmentTest {

    @Test
    @DisplayName("create — should create ACTIVE enrollment when priceAtEnroll is ZERO")
    void create_freeCourse_createsActiveEnrollment() {
        // Given
        User student = new User();
        Course course = new Course();
        BigDecimal priceAtEnroll = BigDecimal.ZERO;

        // When
        Enrollment enrollment = Enrollment.create(student, course, priceAtEnroll);

        // Then
        assertEquals(EnrollmentStatus.ACTIVE, enrollment.getStatus());
        assertEquals(BigDecimal.ZERO, enrollment.getPriceAtEnroll());
        assertNotNull(enrollment.getEnrolledAt());
        assertNotNull(enrollment.getActivatedAt());
        assertEquals(enrollment.getEnrolledAt(), enrollment.getActivatedAt());
        assertSame(student, enrollment.getUser());
        assertSame(course, enrollment.getCourse());
    }

    @Test
    @DisplayName("create — should create PENDING_PAYMENT enrollment when priceAtEnroll is greater than ZERO")
    void create_paidCourse_createsPendingPaymentEnrollment() {
        // Given
        User student = new User();
        Course course = new Course();
        BigDecimal priceAtEnroll = BigDecimal.valueOf(99.99);

        // When
        Enrollment enrollment = Enrollment.create(student, course, priceAtEnroll);

        // Then
        assertEquals(EnrollmentStatus.PENDING_PAYMENT, enrollment.getStatus());
        assertEquals(BigDecimal.valueOf(99.99), enrollment.getPriceAtEnroll());
        assertNotNull(enrollment.getEnrolledAt());
        assertNull(enrollment.getActivatedAt());
        assertSame(student, enrollment.getUser());
        assertSame(course, enrollment.getCourse());
    }

    @Test
    @DisplayName("create — should throw BusinessRuleViolationException when priceAtEnroll is null")
    void create_nullPriceAtEnroll_throwsBusinessRuleViolationException() {
        User student = new User();
        Course course = new Course();

        BusinessRuleViolationException exception = org.junit.jupiter.api.Assertions.assertThrows(
                BusinessRuleViolationException.class,
                () -> Enrollment.create(student, course, null)
        );

        org.junit.jupiter.api.Assertions.assertTrue(exception.getMessage().contains("must not be null"));
    }

    @Test
    @DisplayName("create — should throw BusinessRuleViolationException when priceAtEnroll is negative")
    void create_negativePriceAtEnroll_throwsBusinessRuleViolationException() {
        User student = new User();
        Course course = new Course();

        BusinessRuleViolationException exception = org.junit.jupiter.api.Assertions.assertThrows(
                BusinessRuleViolationException.class,
                () -> Enrollment.create(student, course, BigDecimal.valueOf(-1))
        );

        org.junit.jupiter.api.Assertions.assertTrue(exception.getMessage().contains("must not be negative"));
    }
}
