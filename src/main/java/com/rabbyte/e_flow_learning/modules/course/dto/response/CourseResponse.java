package com.rabbyte.e_flow_learning.modules.course.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

public record CourseResponse(
    @JsonProperty("id")
    UUID id,
    @JsonProperty("title")
    String title,
    @JsonProperty("description")
    String description,
    @JsonProperty("thumbnail_url")
    String thumbnailUrl,
    @JsonProperty("price")
    BigDecimal price,
    @JsonProperty("status")
    String status,
    @JsonProperty("instructor_id")
    UUID instructorId,
    @JsonProperty("created_at")
    Instant createdAt,
    @JsonProperty("updated_at")
    Instant updatedAt
) {}
