package com.rabbyte.e_flow_learning.modules.course.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import com.rabbyte.e_flow_learning.modules.course.constant.CourseStatus;
import com.rabbyte.e_flow_learning.modules.course.domain.Course;
import com.rabbyte.e_flow_learning.modules.course.dto.request.CoursePriceRequest;
import com.rabbyte.e_flow_learning.modules.course.dto.request.CourseRequest;
import com.rabbyte.e_flow_learning.modules.course.dto.response.CourseResponse;
import com.rabbyte.e_flow_learning.modules.course.mapper.CourseMapper;
import com.rabbyte.e_flow_learning.modules.course.mapper.category.CategoryMapper;
import com.rabbyte.e_flow_learning.modules.course.repository.CourseRepository;
import com.rabbyte.e_flow_learning.modules.course.repository.category.CategoryRepository;
import com.rabbyte.e_flow_learning.modules.course.repository.category_course.CategoryCourseRepository;
import com.rabbyte.e_flow_learning.modules.course.service.impl.CourseServiceImpl;
import com.rabbyte.e_flow_learning.modules.user.constant.Role;
import com.rabbyte.e_flow_learning.modules.user.domain.User;
import com.rabbyte.e_flow_learning.shared.exception.BusinessRuleViolationException;
import com.rabbyte.e_flow_learning.shared.exception.ConflictException;
import com.rabbyte.e_flow_learning.shared.exception.ForbiddenException;
import com.rabbyte.e_flow_learning.shared.exception.ResourceNotFoundException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CourseServiceTest {

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private CourseMapper courseMapper;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private CategoryCourseRepository categoryCourseRepository;

    @Mock
    private CategoryMapper categoryMapper;

    @InjectMocks
    private CourseServiceImpl courseService;

    private User instructor;
    private User otherUser;
    private User admin;
    private Course course;
    private CourseResponse courseResponse;
    private UUID courseId;

    @BeforeEach
    void setUp() {
        instructor = new User();
        instructor.setId(UUID.randomUUID());
        instructor.setEmail("instructor@example.com");
        instructor.setRole(Role.INSTRUCTOR);

        otherUser = new User();
        otherUser.setId(UUID.randomUUID());
        otherUser.setEmail("other@example.com");
        otherUser.setRole(Role.INSTRUCTOR);

        admin = new User();
        admin.setId(UUID.randomUUID());
        admin.setEmail("admin@example.com");
        admin.setRole(Role.ADMIN);

        courseId = UUID.randomUUID();
        course = Course.builder()
                .id(courseId)
                .title("Java Programming")
                .description("Learn Java")
                .thumbnailUrl("http://image.png")
                .price(BigDecimal.valueOf(99.99))
                .status(CourseStatus.DRAFT)
                .instructor(instructor)
                .build();

        courseResponse = new CourseResponse(
                courseId,
                course.getTitle(),
                course.getDescription(),
                course.getThumbnailUrl(),
                course.getPrice(),
                course.getStatus().name(),
                instructor.getId(),
                Collections.emptySet(),
                Instant.now(),
                Instant.now());
    }

    @Test
    void shouldCreateCourseSuccessfully() {
        // Given
        CourseRequest request = new CourseRequest("Java Programming", "Learn Java from scratch", "http://image.png",
                BigDecimal.valueOf(99.99), null);
        when(courseRepository.save(any(Course.class))).thenReturn(course);
        when(courseMapper.toCourseResponse(any(Course.class), anySet())).thenReturn(courseResponse);

        // When
        CourseResponse result = courseService.createCourse(request, instructor);

        // Then
        assertNotNull(result);
        assertEquals(courseResponse.id(), result.id());
        verify(courseRepository).save(any(Course.class));
    }

    @Test
    void shouldThrowExceptionWhenCreatingCourseWithNegativePrice() {
        // Given
        CourseRequest request = new CourseRequest("Java Programming", "Learn Java", "http://image.png",
                BigDecimal.valueOf(-10.00), null);

        // When & Then
        assertThrows(BusinessRuleViolationException.class, () -> courseService.createCourse(request, instructor));
        verifyNoInteractions(courseRepository);
    }

    @Test
    void shouldUpdateCourseSuccessfully() {
        // Given
        CourseRequest request = new CourseRequest("Updated Title", "Updated Description", "http://new.png",
                BigDecimal.valueOf(149.99), null);
        when(courseRepository.findById(courseId)).thenReturn(Optional.of(course));
        when(courseRepository.save(course)).thenReturn(course);
        when(categoryCourseRepository.findAllByCourseId(courseId)).thenReturn(Collections.emptyList());
        when(courseMapper.toCourseResponse(eq(course), anySet())).thenReturn(new CourseResponse(
                courseId, request.title(), request.description(), request.thumbnailUrl(), request.price(),
                CourseStatus.DRAFT.name(), instructor.getId(), Collections.emptySet(), Instant.now(), Instant.now()));

        // When
        CourseResponse result = courseService.updateCourse(courseId, request, instructor);

        // Then
        assertNotNull(result);
        assertEquals("Updated Title", result.title());
        assertEquals(BigDecimal.valueOf(149.99), result.price());
    }

    @Test
    void shouldThrowForbiddenWhenNonOwnerUpdatesCourse() {
        // Given
        CourseRequest request = new CourseRequest("Updated Title", "Updated Description", "http://new.png",
                BigDecimal.valueOf(149.99), null);
        when(courseRepository.findById(courseId)).thenReturn(Optional.of(course));

        // When & Then
        assertThrows(ResourceNotFoundException.class, () -> courseService.updateCourse(courseId, request, otherUser));
        verify(courseRepository, never()).save(any(Course.class));
    }

    @Test
    void shouldDeleteCourseSuccessfully() {
        // Given
        when(courseRepository.findById(courseId)).thenReturn(Optional.of(course));

        // When
        courseService.deleteCourse(courseId, instructor);

        // Then
        verify(categoryCourseRepository).deleteAllByCourseId(courseId);
        verify(courseRepository).delete(course);
    }

    @Test
    void shouldThrowForbiddenWhenNonOwnerDeletesCourse() {
        // Given
        when(courseRepository.findById(courseId)).thenReturn(Optional.of(course));

        // When & Then
        assertThrows(ResourceNotFoundException.class, () -> courseService.deleteCourse(courseId, otherUser));
        verify(courseRepository, never()).delete(any(Course.class));
    }

    @Test
    void shouldPublishCourseSuccessfully() {
        // Given - course is DRAFT by default from setUp()
        when(courseRepository.findById(courseId)).thenReturn(Optional.of(course));
        when(courseRepository.save(course)).thenReturn(course);
        when(categoryCourseRepository.findAllByCourseId(courseId)).thenReturn(Collections.emptyList());
        when(courseMapper.toCourseResponse(eq(course), anySet())).thenReturn(new CourseResponse(
                courseId, course.getTitle(), course.getDescription(), course.getThumbnailUrl(), course.getPrice(),
                CourseStatus.PUBLISHED.name(), instructor.getId(), Collections.emptySet(), Instant.now(),
                Instant.now()));

        // When
        CourseResponse result = courseService.publishCourse(courseId, instructor);

        // Then
        assertNotNull(result);
        assertEquals(CourseStatus.PUBLISHED.name(), result.status());
    }

    @Test
    void shouldThrowConflictWhenPublishingAlreadyPublishedCourse() {
        // Given
        course.publish();
        when(courseRepository.findById(courseId)).thenReturn(Optional.of(course));

        // When & Then
        assertThrows(ConflictException.class, () -> courseService.publishCourse(courseId, instructor));
    }

    @Test
    void shouldArchiveCourseByOwnerSuccessfully() {
        // Given
        course.publish();
        when(courseRepository.findById(courseId)).thenReturn(Optional.of(course));
        when(courseRepository.save(course)).thenReturn(course);
        when(categoryCourseRepository.findAllByCourseId(courseId)).thenReturn(Collections.emptyList());
        when(courseMapper.toCourseResponse(eq(course), anySet())).thenReturn(new CourseResponse(
                courseId, course.getTitle(), course.getDescription(), course.getThumbnailUrl(), course.getPrice(),
                CourseStatus.ARCHIVED.name(), instructor.getId(), Collections.emptySet(), Instant.now(),
                Instant.now()));

        // When
        CourseResponse result = courseService.archiveCourse(courseId, instructor);

        // Then
        assertNotNull(result);
        assertEquals(CourseStatus.ARCHIVED.name(), result.status());
    }

    @Test
    void shouldArchiveCourseByAdminSuccessfully() {
        // Given
        course.publish();
        when(courseRepository.findById(courseId)).thenReturn(Optional.of(course));
        when(courseRepository.save(course)).thenReturn(course);
        when(categoryCourseRepository.findAllByCourseId(courseId)).thenReturn(Collections.emptyList());
        when(courseMapper.toCourseResponse(eq(course), anySet())).thenReturn(new CourseResponse(
                courseId, course.getTitle(), course.getDescription(), course.getThumbnailUrl(), course.getPrice(),
                CourseStatus.ARCHIVED.name(), instructor.getId(), Collections.emptySet(), Instant.now(),
                Instant.now()));

        // When
        CourseResponse result = courseService.archiveCourse(courseId, admin);

        // Then
        assertNotNull(result);
        assertEquals(CourseStatus.ARCHIVED.name(), result.status());
    }

    @Test
    void shouldThrowForbiddenWhenNonOwnerNonAdminArchivesCourse() {
        // Given
        when(courseRepository.findById(courseId)).thenReturn(Optional.of(course));

        // When & Then
        assertThrows(ForbiddenException.class, () -> courseService.archiveCourse(courseId, otherUser));
    }

    @Test
    void shouldThrowNotFoundWhenNonOwnerNonAdminUpdatesCoursePrice() {
        // Given
        when(courseRepository.findById(courseId)).thenReturn(Optional.of(course));

        // When & Then
        assertThrows(ResourceNotFoundException.class,
                () -> courseService.updateCoursePrice(courseId, new CoursePriceRequest(BigDecimal.valueOf(150)), otherUser));
    }

    @Test
    void shouldUpdateCoursePriceByOwnerSuccessfully() {
        // Given
        BigDecimal newPrice = BigDecimal.valueOf(150);
        CoursePriceRequest priceRequest = new CoursePriceRequest(newPrice);
        when(courseRepository.findById(courseId)).thenReturn(Optional.of(course));
        when(courseRepository.save(course)).thenReturn(course);
        when(categoryCourseRepository.findAllByCourseId(courseId)).thenReturn(Collections.emptyList());
        when(courseMapper.toCourseResponse(eq(course), anySet())).thenReturn(courseResponse);

        // When
        CourseResponse result = courseService.updateCoursePrice(courseId, priceRequest, instructor);

        // Then
        assertNotNull(result);
        assertEquals(newPrice, course.getPrice());
        verify(courseRepository).save(course);
    }

    @Test
    void shouldUpdateCoursePriceByAdminSuccessfully() {
        // Given
        BigDecimal newPrice = BigDecimal.valueOf(200);
        CoursePriceRequest priceRequest = new CoursePriceRequest(newPrice);
        when(courseRepository.findById(courseId)).thenReturn(Optional.of(course));
        when(courseRepository.save(course)).thenReturn(course);
        when(categoryCourseRepository.findAllByCourseId(courseId)).thenReturn(Collections.emptyList());
        when(courseMapper.toCourseResponse(eq(course), anySet())).thenReturn(courseResponse);

        // When
        CourseResponse result = courseService.updateCoursePrice(courseId, priceRequest, admin);

        // Then
        assertNotNull(result);
        assertEquals(newPrice, course.getPrice());
        verify(courseRepository).save(course);
    }

    @Test
    void shouldGetPublishedCourseByIdWithoutAuthentication() {
        // Given
        course.publish();
        when(courseRepository.findById(courseId)).thenReturn(Optional.of(course));
        when(categoryCourseRepository.findAllByCourseId(courseId)).thenReturn(Collections.emptyList());
        when(courseMapper.toCourseResponse(eq(course), anySet())).thenReturn(courseResponse);

        // When
        CourseResponse result = courseService.getCourseById(courseId, null);

        // Then
        assertNotNull(result);
        verify(courseRepository).findById(courseId);
    }

    @Test
    void shouldGetDraftCourseByIdForOwner() {
        // Given - course is DRAFT by default from setUp()
        when(courseRepository.findById(courseId)).thenReturn(Optional.of(course));
        when(categoryCourseRepository.findAllByCourseId(courseId)).thenReturn(Collections.emptyList());
        when(courseMapper.toCourseResponse(eq(course), anySet())).thenReturn(courseResponse);

        // When
        CourseResponse result = courseService.getCourseById(courseId, instructor);

        // Then
        assertNotNull(result);
    }

    @Test
    void shouldThrowNotFoundForDraftCourseByOtherUser() {
        // Given - course is DRAFT by default from setUp()
        when(courseRepository.findById(courseId)).thenReturn(Optional.of(course));

        // When & Then
        assertThrows(ResourceNotFoundException.class, () -> courseService.getCourseById(courseId, otherUser));
    }

    @Test
    void shouldGetPublishedCoursesPage() {
        // Given
        Pageable pageable = PageRequest.of(0, 10);
        Page<Course> page = new PageImpl<>(Collections.singletonList(course));
        when(courseRepository.findAllByStatus(CourseStatus.PUBLISHED, pageable)).thenReturn(page);
        when(categoryCourseRepository.findAllByCourseIdIn(anyCollection())).thenReturn(Collections.emptyList());
        when(courseMapper.toCourseResponse(eq(course), anySet())).thenReturn(courseResponse);

        // When
        Page<CourseResponse> result = courseService.getPublishedCourses(pageable);

        // Then
        assertNotNull(result);
        assertEquals(1, result.getContent().size());
    }

    @Test
    void shouldGetInstructorCoursesPage() {
        // Given
        Pageable pageable = PageRequest.of(0, 10);
        Page<Course> page = new PageImpl<>(Collections.singletonList(course));
        when(courseRepository.findAllByInstructorId(instructor.getId(), pageable)).thenReturn(page);
        when(categoryCourseRepository.findAllByCourseIdIn(anyCollection())).thenReturn(Collections.emptyList());
        when(courseMapper.toCourseResponse(eq(course), anySet())).thenReturn(courseResponse);

        // When
        Page<CourseResponse> result = courseService.getInstructorCourses(pageable, instructor);

        // Then
        assertNotNull(result);
        assertEquals(1, result.getContent().size());
    }
}
