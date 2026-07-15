package com.rabbyte.e_flow_learning.modules.enrollment.integration;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.rabbyte.e_flow_learning.modules.course.constant.CourseStatus;
import com.rabbyte.e_flow_learning.modules.course.domain.Course;
import com.rabbyte.e_flow_learning.modules.course.repository.CourseRepository;
import com.rabbyte.e_flow_learning.modules.enrollment.constant.EnrollmentStatus;
import com.rabbyte.e_flow_learning.modules.enrollment.domain.Enrollment;
import com.rabbyte.e_flow_learning.modules.enrollment.dto.request.EnrollRequest;
import com.rabbyte.e_flow_learning.modules.enrollment.repository.EnrollmentRepository;
import com.rabbyte.e_flow_learning.modules.enrollment.service.EnrollmentService;
import com.rabbyte.e_flow_learning.modules.user.constant.Provider;
import com.rabbyte.e_flow_learning.modules.user.constant.Role;
import com.rabbyte.e_flow_learning.modules.user.domain.User;
import com.rabbyte.e_flow_learning.modules.user.repository.UserRepository;
import com.rabbyte.e_flow_learning.shared.exception.DuplicateEnrollmentException;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Testcontainers
class EnrollmentRaceConditionIT {

    private static final int THREAD_COUNT = 10;

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private EnrollmentService enrollmentService;

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private UserRepository userRepository;

    private User instructor;
    private User student;

    @BeforeEach
    void setUp() {
        // Instructor riêng — không trùng student, tránh bị block bởi "self-enroll" check
        instructor = userRepository.save(User.builder()
                .email("instructor@test.com")
                .firstName("Instructor")
                .lastName("Test")
                .password("password")
                .role(Role.INSTRUCTOR)
                .provider(Provider.LOCAL)
                .isActive(true)
                .build());

        student = userRepository.save(User.builder()
                .email("student@test.com")
                .firstName("Student")
                .lastName("Test")
                .password("password")
                .role(Role.STUDENT)
                .provider(Provider.LOCAL)
                .isActive(true)
                .build());
    }

    @AfterEach
    void cleanUp() {
        // Không có @Transactional để rollback tự động → phải tự dọn thủ công
        enrollmentRepository.deleteAll();
        courseRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void enroll_concurrentRequests_freeCourse_onlyOneSucceedsWithActiveStatus() throws InterruptedException {
        // Arrange — free course (price = 0)
        Course freeCourse = courseRepository.save(Course.builder()
                .title("Free Course")
                .description("A free course for testing")
                .price(BigDecimal.ZERO)
                .status(CourseStatus.PUBLISHED)
                .instructor(instructor)
                .build());

        EnrollRequest request = new EnrollRequest(freeCourse.getId());
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger duplicateCount = new AtomicInteger(0);

        // Act — 10 threads cùng gọi enroll() đồng thời
        executeConcurrentEnrollments(request, successCount, duplicateCount);

        // Assert
        assertThat(successCount.get()).isEqualTo(1);
        assertThat(duplicateCount.get()).isEqualTo(THREAD_COUNT - 1);

        List<Enrollment> enrollments = enrollmentRepository.findAll();
        assertThat(enrollments).hasSize(1);
        assertThat(enrollments.getFirst().getStatus()).isEqualTo(EnrollmentStatus.ACTIVE);
    }

    @Test
    void enroll_concurrentRequests_paidCourse_onlyOneSucceedsWithPendingPaymentStatus() throws InterruptedException {
        // Arrange — paid course (price > 0)
        Course paidCourse = courseRepository.save(Course.builder()
                .title("Paid Course")
                .description("A paid course for testing")
                .price(new BigDecimal("49.99"))
                .status(CourseStatus.PUBLISHED)
                .instructor(instructor)
                .build());

        EnrollRequest request = new EnrollRequest(paidCourse.getId());
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger duplicateCount = new AtomicInteger(0);

        // Act — 10 threads cùng gọi enroll() đồng thời
        executeConcurrentEnrollments(request, successCount, duplicateCount);

        // Assert
        assertThat(successCount.get()).isEqualTo(1);
        assertThat(duplicateCount.get()).isEqualTo(THREAD_COUNT - 1);

        List<Enrollment> enrollments = enrollmentRepository.findAll();
        assertThat(enrollments).hasSize(1);
        assertThat(enrollments.getFirst().getStatus()).isEqualTo(EnrollmentStatus.PENDING_PAYMENT);
    }

    /**
     * Launches {@value THREAD_COUNT} concurrent threads that all call
     * enrollmentService.enroll() simultaneously via a CountDownLatch gate.
     */
    private void executeConcurrentEnrollments(EnrollRequest request,
                                              AtomicInteger successCount,
                                              AtomicInteger duplicateCount) throws InterruptedException {
        ExecutorService executor = Executors.newFixedThreadPool(THREAD_COUNT);
        CountDownLatch readyLatch = new CountDownLatch(THREAD_COUNT); // tất cả thread đã sẵn sàng
        CountDownLatch startLatch = new CountDownLatch(1);            // cổng mở đồng loạt
        CountDownLatch doneLatch = new CountDownLatch(THREAD_COUNT);  // chờ tất cả hoàn thành

        for (int i = 0; i < THREAD_COUNT; i++) {
            executor.submit(() -> {
                try {
                    readyLatch.countDown();   // báo "tôi đã sẵn sàng"
                    startLatch.await();       // chờ cổng mở
                    User threadStudent = userRepository.findById(student.getId())
                            .orElseThrow(() -> new AssertionError("Student not found"));
                    enrollmentService.enroll(request, threadStudent);
                    successCount.incrementAndGet();
                } catch (DuplicateEnrollmentException e) {
                    duplicateCount.incrementAndGet();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    doneLatch.countDown();
                }
            });
        }

        readyLatch.await();  // đợi tất cả thread vào vị trí
        startLatch.countDown(); // mở cổng — tất cả chạy đồng thời
        doneLatch.await();   // đợi tất cả hoàn thành

        executor.shutdown();
    }
}