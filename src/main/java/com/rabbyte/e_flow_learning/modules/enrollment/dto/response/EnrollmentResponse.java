package com.rabbyte.e_flow_learning.modules.enrollment.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

public record EnrollmentResponse(
        @JsonProperty("id")
        UUID id,
        @JsonProperty("user_id")
        UUID userId,
        @JsonProperty("course_id")
        UUID courseId,
        @JsonProperty("course_title")
        String courseTitle,
        @JsonProperty("status")
        String status,
        @JsonProperty("price_at_enroll")
        BigDecimal priceAtEnroll,
        @JsonProperty("enrolled_at")
        Instant enrolledAt,
        @JsonProperty("activated_at")
        Instant activatedAt,
        @JsonProperty("completed_at")
        Instant completedAt,
        @JsonProperty("cancelled_at")
        Instant cancelledAt,
        @JsonProperty("expired_at")
        Instant expiredAt,
        @JsonProperty("created_at")
        Instant createdAt,
        @JsonProperty("updated_at")
        Instant updatedAt
) {}
