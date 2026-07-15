package com.rabbyte.e_flow_learning.modules.enrollment.controller;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.rabbyte.e_flow_learning.modules.enrollment.dto.request.EnrollRequest;
import com.rabbyte.e_flow_learning.modules.enrollment.dto.response.EnrollmentResponse;
import com.rabbyte.e_flow_learning.modules.enrollment.service.EnrollmentService;
import com.rabbyte.e_flow_learning.modules.user.domain.User;
import com.rabbyte.e_flow_learning.shared.response.ApiResponse;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/enrollments")
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    @PostMapping
    @PreAuthorize("hasAuthority('STUDENT')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<EnrollmentResponse> enroll(
            @Valid @RequestBody EnrollRequest request,
            @AuthenticationPrincipal User currentUser
    ) {
        EnrollmentResponse response = enrollmentService.enroll(request, currentUser);
        return ApiResponse.success("Enrollment created successfully", response);
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    // Note: isAuthenticated() allows both STUDENT and ADMIN (with ownership bypass in service layer)
    // This is intentional - service layer handles ownership check, not security layer
    public ApiResponse<EnrollmentResponse> getById(
            @PathVariable UUID id,
            @AuthenticationPrincipal User currentUser
    ) {
        EnrollmentResponse response = enrollmentService.getById(id, currentUser);
        return ApiResponse.success("Enrollment retrieved successfully", response);
    }

    @GetMapping("/me")
    @PreAuthorize("hasAuthority('STUDENT')")
    public ApiResponse<Page<EnrollmentResponse>> getMyEnrollments(
            @AuthenticationPrincipal User currentUser,
            Pageable pageable
    ) {
        Page<EnrollmentResponse> response = enrollmentService.getMyEnrollments(currentUser, pageable);
        return ApiResponse.success("Enrollments retrieved successfully", response);
    }

    @PatchMapping("/{id}/cancel")
    @PreAuthorize("isAuthenticated()")
    // Note: isAuthenticated() allows service layer to handle ownership check consistently
    // With invariant that enrollment.user is always STUDENT (enforced in enroll()),
    // non-owners receive 404, maintaining consistent security pattern
    public ApiResponse<EnrollmentResponse> cancel(
            @PathVariable UUID id,
            @AuthenticationPrincipal User currentUser
    ) {
        EnrollmentResponse response = enrollmentService.cancel(id, currentUser);
        return ApiResponse.success("Enrollment cancelled successfully", response);
    }
}
