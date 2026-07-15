package com.rabbyte.e_flow_learning.modules.course.integration;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.rabbyte.e_flow_learning.modules.course.constant.CourseStatus;
import com.rabbyte.e_flow_learning.modules.course.domain.Course;
import com.rabbyte.e_flow_learning.modules.course.repository.CourseRepository;
import com.rabbyte.e_flow_learning.modules.user.constant.Provider;
import com.rabbyte.e_flow_learning.modules.user.constant.Role;
import com.rabbyte.e_flow_learning.modules.user.domain.User;
import com.rabbyte.e_flow_learning.modules.user.repository.UserRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Testcontainers
class CourseConstraintIT {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private UserRepository userRepository;

    private User instructor;

    @BeforeEach
    void setUp() {
        instructor = userRepository.save(User.builder()
                .email("instructor@test.com")
                .firstName("Instructor")
                .lastName("Test")
                .password("password")
                .role(Role.INSTRUCTOR)
                .provider(Provider.LOCAL)
                .isActive(true)
                .build());
    }

    @AfterEach
    void cleanUp() {
        courseRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void insert_publishedCourseWithNullPrice_throwsDataIntegrityViolationException() {
        // Arrange - bypass service layer, simulate "different path to insert invalid
        // data"
        Course course = Course.builder()
                .title("Invalid Course")
                .description("Course with null price but PUBLISHED status")
                .price(null) // Violation: PUBLISHED course must have price
                .status(CourseStatus.PUBLISHED)
                .instructor(instructor)
                .build();

        // Act & Assert - use saveAndFlush() to trigger constraint immediately
        assertThatThrownBy(() -> courseRepository.saveAndFlush(course))
                .isInstanceOf(DataIntegrityViolationException.class);

        // Verify - no record was created in DB due to constraint violation
        assertThat(courseRepository.count()).isZero();
    }

    @Test
    void update_draftCourseToPublishedWithNullPrice_throwsDataIntegrityViolationException() {
        // Arrange - create DRAFT course with null price (valid state)
        Course course = courseRepository.save(Course.builder()
                .title("Draft Course")
                .description("Course with null price in DRAFT status")
                .price(null)
                .status(CourseStatus.DRAFT)
                .instructor(instructor)
                .build());

        // Act - bypass service layer, simulate "different update path"
        course.publish(); // Violation: PUBLISHED course must have price

        // Assert - use saveAndFlush() to trigger constraint immediately
        assertThatThrownBy(() -> courseRepository.saveAndFlush(course))
                .isInstanceOf(DataIntegrityViolationException.class);

        // Verify - course still has DRAFT status in DB (transaction rollback)
        Course reloaded = courseRepository.findById(course.getId())
                .orElseThrow(() -> new AssertionError("Course should still exist"));
        assertThat(reloaded.getStatus()).isEqualTo(CourseStatus.DRAFT);
    }
}
