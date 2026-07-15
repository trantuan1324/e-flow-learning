package com.rabbyte.e_flow_learning.modules.course.dto.request;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.DecimalMin;

public record CoursePriceRequest(
    @JsonProperty("price")
    @DecimalMin(value = "0.0", message = "Price must not be negative")
    BigDecimal price
) {}
