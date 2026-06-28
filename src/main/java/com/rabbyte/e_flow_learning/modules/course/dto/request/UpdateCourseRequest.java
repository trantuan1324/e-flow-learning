package com.rabbyte.e_flow_learning.modules.course.dto.request;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;

public record UpdateCourseRequest(
    @JsonProperty("title")
    @Size(max = 255, message = "Title must not exceed 255 characters")
    String title,

    @JsonProperty("description")
    String description,

    @JsonProperty("thumbnail_url")
    String thumbnailUrl,

    @DecimalMin(value = "0.0", message = "Price must not be negative")
    @JsonProperty("price")
    BigDecimal price
) {}
