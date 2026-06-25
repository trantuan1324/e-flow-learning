package com.rabbyte.e_flow_learning.modules.auth.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.rabbyte.e_flow_learning.modules.auth.dto.response.UserResponse;
import com.rabbyte.e_flow_learning.modules.user.domain.User;

@Mapper(componentModel = "spring")
public interface UserMapper {
    @Mapping(target = "id", expression = "java(user.getId() != null ? user.getId().toString() : null)")
    @Mapping(target = "role", expression = "java(user.getRole() != null ? user.getRole().name() : null)")
    UserResponse toUserResponse(User user);
}
