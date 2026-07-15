package com.rabbyte.e_flow_learning.modules.enrollment.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import com.rabbyte.e_flow_learning.modules.course.domain.Course;
import com.rabbyte.e_flow_learning.modules.enrollment.constant.EnrollmentStatus;
import com.rabbyte.e_flow_learning.modules.user.domain.User;
import com.rabbyte.e_flow_learning.shared.domain.BaseEntity;
import com.rabbyte.e_flow_learning.shared.annotation.GenerateUuidV7;
import com.rabbyte.e_flow_learning.shared.exception.BusinessRuleViolationException;
import com.rabbyte.e_flow_learning.shared.exception.InvalidEnrollmentStateException;

@Entity
@Table(name = "enrollments")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Enrollment extends BaseEntity {

    @Id
    @GenerateUuidV7
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @Column(name = "status", nullable = false)
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    private EnrollmentStatus status = EnrollmentStatus.PENDING_PAYMENT;

    @Column(name = "price_at_enroll", nullable = false)
    private BigDecimal priceAtEnroll;

    @Column(name = "enrolled_at", nullable = false)
    private Instant enrolledAt;

    public static Enrollment create(User user, Course course, BigDecimal priceAtEnroll) {
        if (priceAtEnroll == null) {
            throw new BusinessRuleViolationException("Price at enroll must not be null");
        }
        if (priceAtEnroll.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessRuleViolationException("Price at enroll must not be negative");
        }

        Enrollment enrollment = new Enrollment();
        enrollment.user = user;
        enrollment.course = course;
        enrollment.priceAtEnroll = priceAtEnroll;
        enrollment.enrolledAt = Instant.now();

        if (priceAtEnroll.compareTo(BigDecimal.ZERO) == 0) {
            enrollment.status = EnrollmentStatus.ACTIVE;
            enrollment.activatedAt = enrollment.enrolledAt;
        } else {
            enrollment.status = EnrollmentStatus.PENDING_PAYMENT;
        }
        return enrollment;
    }

    @Column(name = "activated_at")
    private Instant activatedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @Column(name = "expired_at")
    private Instant expiredAt;

    @PrePersist
    public void prePersist() {
        if (enrolledAt == null) {
            enrolledAt = Instant.now();
        }
    }

    public void activate() {
        if (!this.status.canTransitionTo(EnrollmentStatus.ACTIVE)) {
            throw new InvalidEnrollmentStateException(
                    "Cannot transition enrollment from status: " + this.status + " to ACTIVE");
        }
        this.status = EnrollmentStatus.ACTIVE;
        this.activatedAt = Instant.now();
    }

    public void cancel() {
        if (!this.status.canTransitionTo(EnrollmentStatus.CANCELLED)) {
            throw new InvalidEnrollmentStateException(
                    "Cannot transition enrollment from status: " + this.status + " to CANCELLED");
        }
        this.status = EnrollmentStatus.CANCELLED;
        this.cancelledAt = Instant.now();
    }

    public void complete() {
        if (!this.status.canTransitionTo(EnrollmentStatus.COMPLETED)) {
            throw new InvalidEnrollmentStateException(
                    "Cannot transition enrollment from status: " + this.status + " to COMPLETED");
        }
        this.status = EnrollmentStatus.COMPLETED;
        this.completedAt = Instant.now();
    }

    public void expire() {
        if (!this.status.canTransitionTo(EnrollmentStatus.EXPIRED)) {
            throw new InvalidEnrollmentStateException(
                    "Cannot transition enrollment from status: " + this.status + " to EXPIRED");
        }
        this.status = EnrollmentStatus.EXPIRED;
        this.expiredAt = Instant.now();
    }
}
