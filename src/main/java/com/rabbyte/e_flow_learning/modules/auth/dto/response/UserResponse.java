package com.rabbyte.e_flow_learning.modules.auth.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

public record UserResponse(
    @JsonProperty("id")
    String id,

    @JsonProperty("email")
    String email,

    @JsonProperty("first_name")
    String firstName,

    @JsonProperty("last_name")
    String lastName,

    @JsonProperty("avatar_url")
    String avatarUrl,

    @JsonProperty("role")
    String role
) {
    
}
