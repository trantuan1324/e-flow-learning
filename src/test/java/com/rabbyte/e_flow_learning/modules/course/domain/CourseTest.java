package com.rabbyte.e_flow_learning.modules.course.domain;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import com.rabbyte.e_flow_learning.modules.course.constant.CourseStatus;
import com.rabbyte.e_flow_learning.shared.exception.BusinessRuleViolationException;

class CourseTest {

    @Test
    @DisplayName("updateDetails — should update details successfully when course is in DRAFT status")
    void updateDetails_inDraftStatus_updatesSuccessfully() {
        // Given
        Course course = Course.builder()
                .title("Old Title")
                .description("Old Desc")
                .thumbnailUrl("http://old.jpg")
                .price(BigDecimal.valueOf(50))
                .status(CourseStatus.DRAFT)
                .build();

        // When
        course.updateDetails("New Title", "New Desc", "http://new.jpg", BigDecimal.valueOf(100));

        // Then
        assertEquals("New Title", course.getTitle());
        assertEquals("New Desc", course.getDescription());
        assertEquals("http://new.jpg", course.getThumbnailUrl());
        assertEquals(BigDecimal.valueOf(100), course.getPrice());
    }

    @Test
    @DisplayName("updateDetails — should throw BusinessRuleViolationException when updating published course with null price")
    void updateDetails_publishedCourseWithNullPrice_throwsBusinessRuleViolationException() {
        // Given
        Course course = Course.builder()
                .title("Published Course")
                .price(BigDecimal.valueOf(100))
                .status(CourseStatus.PUBLISHED)
                .build();

        // When & Then
        BusinessRuleViolationException exception = assertThrows(
                BusinessRuleViolationException.class,
                () -> course.updateDetails("Updated Title", "Updated Desc", "http://new.jpg", null)
        );

        assertTrue(exception.getMessage().contains("Published course must have a non-null price"));
    }

    @Test
    @DisplayName("updateDetails — should update details successfully when published course receives valid price")
    void updateDetails_publishedCourseWithValidPrice_updatesSuccessfully() {
        // Given
        Course course = Course.builder()
                .title("Published Course")
                .price(BigDecimal.valueOf(100))
                .status(CourseStatus.PUBLISHED)
                .build();

        // When
        course.updateDetails("Updated Title", "Updated Desc", "http://new.jpg", BigDecimal.valueOf(150));

        // Then
        assertEquals("Updated Title", course.getTitle());
        assertEquals(BigDecimal.valueOf(150), course.getPrice());
    }

    @Test
    @DisplayName("publish — should format error message in lowercase when transitioning from invalid state")
    void publish_invalidTransition_formatsErrorMessageInLowerCase() {
        // Given
        Course course = Course.builder()
                .title("Archived Course")
                .price(BigDecimal.valueOf(100))
                .status(CourseStatus.ARCHIVED)
                .build();

        // When & Then
        BusinessRuleViolationException exception = assertThrows(
                BusinessRuleViolationException.class,
                course::publish
        );

        assertTrue(exception.getMessage().contains("archived"));
    }

    @Nested
    @DisplayName("updatePrice() unit tests")
    class UpdatePriceTests {

        @Test
        @DisplayName("Case 1: ARCHIVED status — should throw BusinessRuleViolationException when updating price")
        void updatePrice_archivedCourse_throwsBusinessRuleViolationException() {
            Course course = Course.builder()
                    .title("Archived Course")
                    .price(BigDecimal.valueOf(100))
                    .status(CourseStatus.ARCHIVED)
                    .build();

            BusinessRuleViolationException exception = assertThrows(
                    BusinessRuleViolationException.class,
                    () -> course.updatePrice(BigDecimal.valueOf(200))
            );

            assertTrue(exception.getMessage().contains("Cannot update price for an archived course"));
        }

        @Test
        @DisplayName("Case 2: PUBLISHED status + null price — should throw BusinessRuleViolationException")
        void updatePrice_publishedCourseWithNullPrice_throwsBusinessRuleViolationException() {
            Course course = Course.builder()
                    .title("Published Course")
                    .price(BigDecimal.valueOf(100))
                    .status(CourseStatus.PUBLISHED)
                    .build();

            BusinessRuleViolationException exception = assertThrows(
                    BusinessRuleViolationException.class,
                    () -> course.updatePrice(null)
            );

            assertTrue(exception.getMessage().contains("Published course must have a non-null price"));
        }

        @Test
        @DisplayName("Case 3: Negative price — should throw BusinessRuleViolationException")
        void updatePrice_negativePrice_throwsBusinessRuleViolationException() {
            Course course = Course.builder()
                    .title("Course")
                    .price(BigDecimal.valueOf(100))
                    .status(CourseStatus.DRAFT)
                    .build();

            BusinessRuleViolationException exception = assertThrows(
                    BusinessRuleViolationException.class,
                    () -> course.updatePrice(BigDecimal.valueOf(-10))
            );

            assertTrue(exception.getMessage().contains("Price must not be negative"));
        }

        @Test
        @DisplayName("Case 4: DRAFT or PUBLISHED status + valid price — should update price successfully")
        void updatePrice_draftOrPublishedCourseValidPrice_updatesSuccessfully() {
            // DRAFT
            Course draftCourse = Course.builder()
                    .title("Draft Course")
                    .price(BigDecimal.valueOf(100))
                    .status(CourseStatus.DRAFT)
                    .build();

            draftCourse.updatePrice(BigDecimal.valueOf(200));
            assertEquals(BigDecimal.valueOf(200), draftCourse.getPrice());

            // PUBLISHED
            Course publishedCourse = Course.builder()
                    .title("Published Course")
                    .price(BigDecimal.valueOf(100))
                    .status(CourseStatus.PUBLISHED)
                    .build();

            publishedCourse.updatePrice(BigDecimal.valueOf(250));
            assertEquals(BigDecimal.valueOf(250), publishedCourse.getPrice());
        }

        @Test
        @DisplayName("Case 5: PUBLISHED status to ZERO (free) — should update price to 0 successfully")
        void updatePrice_publishedCourseToFree_updatesSuccessfully() {
            Course publishedCourse = Course.builder()
                    .title("Paid Published Course")
                    .price(BigDecimal.valueOf(500000))
                    .status(CourseStatus.PUBLISHED)
                    .build();

            publishedCourse.updatePrice(BigDecimal.ZERO);

            assertEquals(BigDecimal.ZERO, publishedCourse.getPrice());
        }
    }
}
