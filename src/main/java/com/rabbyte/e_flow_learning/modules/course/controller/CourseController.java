package com.rabbyte.e_flow_learning.modules.course.controller;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.rabbyte.e_flow_learning.modules.course.dto.request.CoursePriceRequest;
import com.rabbyte.e_flow_learning.modules.course.dto.request.CourseRequest;
import com.rabbyte.e_flow_learning.modules.course.dto.response.CourseResponse;
import com.rabbyte.e_flow_learning.modules.course.service.CourseService;
import com.rabbyte.e_flow_learning.modules.user.domain.User;
import com.rabbyte.e_flow_learning.shared.response.ApiResponse;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/courses")
public class CourseController {

    private final CourseService courseService;

    @PostMapping
    @PreAuthorize("hasAuthority('INSTRUCTOR')")
    public ApiResponse<CourseResponse> createCourse(
            @Valid @RequestBody CourseRequest request,
            @AuthenticationPrincipal User currentUser
    ) {
        CourseResponse response = courseService.createCourse(request, currentUser);
        return ApiResponse.success("Course created successfully", response);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('INSTRUCTOR')")
    public ApiResponse<CourseResponse> updateCourse(
            @PathVariable UUID id,
            @Valid @RequestBody CourseRequest request,
            @AuthenticationPrincipal User currentUser
    ) {
        CourseResponse response = courseService.updateCourse(id, request, currentUser);
        return ApiResponse.success("Course updated successfully", response);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('INSTRUCTOR')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCourse(
            @PathVariable UUID id,
            @AuthenticationPrincipal User currentUser
    ) {
        courseService.deleteCourse(id, currentUser);
    }

    @PatchMapping("/{id}/publish")
    @PreAuthorize("hasAuthority('INSTRUCTOR')")
    public ApiResponse<CourseResponse> publishCourse(
            @PathVariable UUID id,
            @AuthenticationPrincipal User currentUser
    ) {
        CourseResponse response = courseService.publishCourse(id, currentUser);
        return ApiResponse.success("Course published successfully", response);
    }

    @PatchMapping("/{id}/archive")
    @PreAuthorize("hasAnyAuthority('INSTRUCTOR', 'ADMIN')")
    public ApiResponse<CourseResponse> archiveCourse(
            @PathVariable UUID id,
            @AuthenticationPrincipal User currentUser
    ) {
        CourseResponse response = courseService.archiveCourse(id, currentUser);
        return ApiResponse.success("Course archived successfully", response);
    }

    @PatchMapping("/{id}/price")
    @PreAuthorize("hasAnyAuthority('INSTRUCTOR', 'ADMIN')")
    public ApiResponse<CourseResponse> updateCoursePrice(
            @PathVariable UUID id,
            @Valid @RequestBody CoursePriceRequest request,
            @AuthenticationPrincipal User currentUser
    ) {
        CourseResponse response = courseService.updateCoursePrice(id, request, currentUser);
        return ApiResponse.success("Course price updated successfully", response);
    }

    @GetMapping
    public ApiResponse<Page<CourseResponse>> getPublishedCourses(Pageable pageable) {
        Page<CourseResponse> response = courseService.getPublishedCourses(pageable);
        return ApiResponse.success("Published courses retrieved successfully", response);
    }

    @GetMapping("/{id}")
    public ApiResponse<CourseResponse> getCourseById(
            @PathVariable UUID id,
            @AuthenticationPrincipal User currentUser
    ) {
        CourseResponse response = courseService.getCourseById(id, currentUser);
        return ApiResponse.success("Course details retrieved successfully", response);
    }
}
