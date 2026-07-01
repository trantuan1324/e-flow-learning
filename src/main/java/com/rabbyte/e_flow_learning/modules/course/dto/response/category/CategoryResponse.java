package com.rabbyte.e_flow_learning.modules.course.dto.response.category;

import java.time.Instant;
import com.fasterxml.jackson.annotation.JsonProperty;

public record CategoryResponse(
    @JsonProperty("id")
    Integer id,

    @JsonProperty("name")
    String name,

    @JsonProperty("slug")
    String slug,

    @JsonProperty("parent_id")
    Integer parentId,

    @JsonProperty("parent_name")
    String parentName,

    @JsonProperty("created_at")
    Instant createdAt,

    @JsonProperty("updated_at")
    Instant updatedAt
) {}
