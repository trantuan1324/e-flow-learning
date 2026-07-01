package com.rabbyte.e_flow_learning.modules.course.dto.request.category;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoryRequest(
    @NotBlank(message = "Category name must not be blank")
    @Size(max = 255, message = "Category name must not exceed 255 characters")
    @JsonProperty("name")
    String name,

    @JsonProperty("parent_id")
    Integer parentId
) {}
