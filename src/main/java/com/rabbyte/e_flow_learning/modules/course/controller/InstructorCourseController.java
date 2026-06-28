package com.rabbyte.e_flow_learning.modules.course.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.rabbyte.e_flow_learning.modules.course.dto.response.CourseResponse;
import com.rabbyte.e_flow_learning.modules.course.service.CourseService;
import com.rabbyte.e_flow_learning.modules.user.domain.User;
import com.rabbyte.e_flow_learning.shared.response.ApiResponse;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/instructor/courses")
public class InstructorCourseController {

    private final CourseService courseService;

    @GetMapping
    @PreAuthorize("hasAuthority('INSTRUCTOR')")
    public ApiResponse<Page<CourseResponse>> getInstructorCourses(
            Pageable pageable,
            @AuthenticationPrincipal User currentUser
    ) {
        Page<CourseResponse> response = courseService.getInstructorCourses(pageable, currentUser);
        return ApiResponse.success("Instructor courses retrieved successfully", response);
    }
}
