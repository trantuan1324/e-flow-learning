package com.rabbyte.e_flow_learning.modules.course.domain;

import java.math.BigDecimal;
import java.util.UUID;

import com.rabbyte.e_flow_learning.shared.annotation.GenerateUuidV7;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import com.rabbyte.e_flow_learning.modules.course.constant.CourseStatus;
import com.rabbyte.e_flow_learning.modules.user.domain.User;
import com.rabbyte.e_flow_learning.shared.domain.BaseEntity;
import com.rabbyte.e_flow_learning.shared.exception.BusinessRuleViolationException;

@Entity
@Table(name = "courses")
@Getter
@NoArgsConstructor
@Builder
public class Course extends BaseEntity {
    @Id
    @GenerateUuidV7
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "title", nullable = false)
    private String title;

    @Column(name = "description")
    private String description;

    @Column(name = "thumbnail_url")
    private String thumbnailUrl;

    @Column(name = "price")
    private BigDecimal price;

    @Column(name = "status", nullable = false)
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private CourseStatus status = CourseStatus.DRAFT;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "instructor_id")
    @Setter
    private User instructor;

    public Course(UUID id, String title, String description, String thumbnailUrl, BigDecimal price, CourseStatus status, User instructor) {
        this.status = status != null ? status : CourseStatus.DRAFT;
        validatePriceInvariant(price);
        this.id = id;
        this.title = title;
        this.description = description;
        this.thumbnailUrl = thumbnailUrl;
        this.price = price;
        this.instructor = instructor;
    }

    public void updateDetails(String title, String description, String thumbnailUrl, BigDecimal price) {
        validatePriceInvariant(price);
        this.title = title;
        this.description = description;
        this.thumbnailUrl = thumbnailUrl;
        this.price = price;
    }

    public void updatePrice(BigDecimal newPrice) {
        if (this.status == CourseStatus.ARCHIVED) {
            throw new BusinessRuleViolationException("Cannot update price for an archived course");
        }
        validatePriceInvariant(newPrice);
        this.price = newPrice;
    }

    public void publish() {
        if (this.price == null) {
            throw new BusinessRuleViolationException("Course must have a price to be published");
        }

        if (!this.status.canTransitionTo(CourseStatus.PUBLISHED)) {
            throw new BusinessRuleViolationException("Course cannot be published from status " + this.status.name().toLowerCase());
        }
        this.status = CourseStatus.PUBLISHED;
    }

    public void archive() {
        if (!this.status.canTransitionTo(CourseStatus.ARCHIVED)) {
            throw new BusinessRuleViolationException("Course cannot be archived from status " + this.status.name().toLowerCase());
        }
        this.status = CourseStatus.ARCHIVED;
    }

    public void draft() {
        if (!this.status.canTransitionTo(CourseStatus.DRAFT)) {
            throw new BusinessRuleViolationException("Course cannot be drafted from status " + this.status.name().toLowerCase());
        }
        this.status = CourseStatus.DRAFT;
    }

    private void validatePriceInvariant(BigDecimal price) {
        if (price != null && price.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessRuleViolationException("Price must not be negative");
        }
        if (this.status == CourseStatus.PUBLISHED && price == null) {
            throw new BusinessRuleViolationException("Published course must have a non-null price");
        }
    }
}
