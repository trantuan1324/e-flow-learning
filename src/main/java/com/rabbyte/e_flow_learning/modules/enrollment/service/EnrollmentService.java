package com.rabbyte.e_flow_learning.modules.enrollment.service;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.rabbyte.e_flow_learning.modules.enrollment.dto.request.EnrollRequest;
import com.rabbyte.e_flow_learning.modules.enrollment.dto.response.EnrollmentResponse;
import com.rabbyte.e_flow_learning.modules.user.domain.User;

public interface EnrollmentService {
    EnrollmentResponse enroll(EnrollRequest request, User currentUser);
    EnrollmentResponse getById(UUID id, User requester);
    Page<EnrollmentResponse> getMyEnrollments(User currentUser, Pageable pageable);
    EnrollmentResponse cancel(UUID id, User requester);
}
