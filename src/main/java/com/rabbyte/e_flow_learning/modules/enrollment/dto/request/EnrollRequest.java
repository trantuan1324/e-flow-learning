package com.rabbyte.e_flow_learning.modules.enrollment.dto.request;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;

public record EnrollRequest(
        @NotNull(message = "Course ID is required")
        @JsonProperty("course_id")
        UUID courseId
) {}
