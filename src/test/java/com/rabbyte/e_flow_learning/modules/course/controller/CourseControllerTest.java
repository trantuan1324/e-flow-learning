package com.rabbyte.e_flow_learning.modules.course.controller;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.MethodParameter;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import com.rabbyte.e_flow_learning.modules.course.dto.request.CoursePriceRequest;
import com.rabbyte.e_flow_learning.modules.course.dto.request.CourseRequest;
import com.rabbyte.e_flow_learning.modules.course.dto.response.CourseResponse;
import com.rabbyte.e_flow_learning.modules.course.service.CourseService;
import com.rabbyte.e_flow_learning.modules.user.constant.Role;
import com.rabbyte.e_flow_learning.modules.user.domain.User;
import com.rabbyte.e_flow_learning.shared.exception.GlobalExceptionHandle;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class CourseControllerTest {

    private MockMvc mockMvc;
    private MockMvc mockMvcInstructor;

    @Mock
    private CourseService courseService;

    @InjectMocks
    private CourseController courseController;

    @InjectMocks
    private InstructorCourseController instructorCourseController;

    private User currentUser;

    @BeforeEach
    void setUp() {
        currentUser = new User();
        currentUser.setId(UUID.randomUUID());
        currentUser.setEmail("instructor@example.com");
        currentUser.setRole(Role.INSTRUCTOR);

        mockMvc = MockMvcBuilders.standaloneSetup(courseController)
                .setControllerAdvice(new GlobalExceptionHandle())
                .setCustomArgumentResolvers(
                        new MockAuthenticationPrincipalResolver(currentUser),
                        new PageableHandlerMethodArgumentResolver()
                )
                .build();

        mockMvcInstructor = MockMvcBuilders.standaloneSetup(instructorCourseController)
                .setControllerAdvice(new GlobalExceptionHandle())
                .setCustomArgumentResolvers(
                        new MockAuthenticationPrincipalResolver(currentUser),
                        new PageableHandlerMethodArgumentResolver()
                )
                .build();
    }

    @Test
    void shouldCreateCourseSuccessfully() throws Exception {
        // Given
        String requestBody = "{\"title\":\"Java Programming\",\"description\":\"Learn Java\",\"thumbnailUrl\":\"http://thumb.png\",\"price\":99.99}";
        CourseResponse response = new CourseResponse(
                UUID.randomUUID(), "Java Programming", "Learn Java", "http://thumb.png",
                BigDecimal.valueOf(99.99), "DRAFT", currentUser.getId(), Collections.emptySet(), Instant.now(), Instant.now()
        );

        when(courseService.createCourse(any(CourseRequest.class), any(User.class))).thenReturn(response);

        // When & Then
        mockMvc.perform(post("/api/v1/courses")
                         .contentType(MediaType.APPLICATION_JSON)
                         .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Course created successfully"))
                .andExpect(jsonPath("$.data.title").value("Java Programming"))
                .andExpect(jsonPath("$.data.status").value("DRAFT"));
    }

    @Test
    void shouldFailValidationWhenCreatingCourseWithNegativePrice() throws Exception {
        // Given
        String requestBody = "{\"title\":\"Java Programming\",\"description\":\"Learn Java\",\"thumbnailUrl\":\"http://thumb.png\",\"price\":-10.00}";

        // When & Then
        mockMvc.perform(post("/api/v1/courses")
                         .contentType(MediaType.APPLICATION_JSON)
                         .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.data.price").value("Price must not be negative"));
    }

    @Test
    void shouldUpdateCourseSuccessfully() throws Exception {
        // Given
        UUID courseId = UUID.randomUUID();
        String requestBody = "{\"title\":\"Updated Java\",\"description\":\"Updated Description\",\"thumbnailUrl\":\"http://new.png\",\"price\":149.99}";
        CourseResponse response = new CourseResponse(
                courseId, "Updated Java", "Updated Description", "http://new.png",
                BigDecimal.valueOf(149.99), "DRAFT", currentUser.getId(), Collections.emptySet(), Instant.now(), Instant.now()
        );

        when(courseService.updateCourse(eq(courseId), any(CourseRequest.class), any(User.class))).thenReturn(response);

        // When & Then
        mockMvc.perform(put("/api/v1/courses/{id}", courseId)
                         .contentType(MediaType.APPLICATION_JSON)
                         .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.title").value("Updated Java"));
    }

    @Test
    void shouldDeleteCourseSuccessfully() throws Exception {
        // Given
        UUID courseId = UUID.randomUUID();
        doNothing().when(courseService).deleteCourse(eq(courseId), any(User.class));

        // When & Then
        mockMvc.perform(delete("/api/v1/courses/{id}", courseId))
                .andExpect(status().isNoContent());
    }

    @Test
    void shouldPublishCourseSuccessfully() throws Exception {
        // Given
        UUID courseId = UUID.randomUUID();
        CourseResponse response = new CourseResponse(
                courseId, "Java", "Learn Java", "url", BigDecimal.TEN,
                "PUBLISHED", currentUser.getId(), Collections.emptySet(), Instant.now(), Instant.now()
        );

        when(courseService.publishCourse(eq(courseId), any(User.class))).thenReturn(response);

        // When & Then
        mockMvc.perform(patch("/api/v1/courses/{id}/publish", courseId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("PUBLISHED"));
    }

    @Test
    void shouldArchiveCourseSuccessfully() throws Exception {
        // Given
        UUID courseId = UUID.randomUUID();
        CourseResponse response = new CourseResponse(
                courseId, "Java", "Learn Java", "url", BigDecimal.TEN,
                "ARCHIVED", currentUser.getId(), Collections.emptySet(), Instant.now(), Instant.now()
        );

        when(courseService.archiveCourse(eq(courseId), any(User.class))).thenReturn(response);

        // When & Then
        mockMvc.perform(patch("/api/v1/courses/{id}/archive", courseId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("ARCHIVED"));
    }

    @Test
    void shouldUpdateCoursePriceSuccessfully() throws Exception {
        // Given
        UUID courseId = UUID.randomUUID();
        String requestBody = "{\"price\":149.99}";
        CourseResponse response = new CourseResponse(
                courseId, "Java", "Learn Java", "url", BigDecimal.valueOf(149.99),
                "PUBLISHED", currentUser.getId(), Collections.emptySet(), Instant.now(), Instant.now()
        );

        when(courseService.updateCoursePrice(eq(courseId), any(CoursePriceRequest.class), any(User.class))).thenReturn(response);

        // When & Then
        mockMvc.perform(patch("/api/v1/courses/{id}/price", courseId)
                         .contentType(MediaType.APPLICATION_JSON)
                         .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Course price updated successfully"))
                .andExpect(jsonPath("$.data.price").value(149.99));
    }

    @Test
    void shouldFailValidationWhenUpdatingCoursePriceWithNegativePrice() throws Exception {
        // Given
        UUID courseId = UUID.randomUUID();
        String requestBody = "{\"price\":-10.00}";

        // When & Then
        mockMvc.perform(patch("/api/v1/courses/{id}/price", courseId)
                         .contentType(MediaType.APPLICATION_JSON)
                         .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.data.price").value("Price must not be negative"));
    }

    @Test
    void shouldGetPublishedCourses() throws Exception {
        // Given
        CourseResponse response = new CourseResponse(
                UUID.randomUUID(), "Java", "Learn Java", "url", BigDecimal.TEN,
                "PUBLISHED", currentUser.getId(), Collections.emptySet(), Instant.now(), Instant.now()
        );

        when(courseService.getPublishedCourses(any(Pageable.class))).thenReturn(new PageImpl<>(Collections.singletonList(response), PageRequest.of(0, 10), 1));

        // When & Then
        mockMvc.perform(get("/api/v1/courses")
                         .param("page", "0")
                         .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].title").value("Java"));
    }

    @Test
    void shouldGetInstructorCourses() throws Exception {
        // Given
        CourseResponse response = new CourseResponse(
                UUID.randomUUID(), "Java", "Learn Java", "url", BigDecimal.TEN,
                "DRAFT", currentUser.getId(), Collections.emptySet(), Instant.now(), Instant.now()
        );

        when(courseService.getInstructorCourses(any(Pageable.class), any(User.class))).thenReturn(new PageImpl<>(Collections.singletonList(response), PageRequest.of(0, 10), 1));

        // When & Then
        mockMvcInstructor.perform(get("/api/v1/instructor/courses")
                         .param("page", "0")
                         .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].title").value("Java"));
    }

    private static class MockAuthenticationPrincipalResolver implements HandlerMethodArgumentResolver {
        private final User mockUser;

        public MockAuthenticationPrincipalResolver(User mockUser) {
            this.mockUser = mockUser;
        }

        @Override
        public boolean supportsParameter(MethodParameter parameter) {
            return parameter.hasParameterAnnotation(AuthenticationPrincipal.class);
        }

        @Override
        public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                      NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
            return mockUser;
        }
    }
}
