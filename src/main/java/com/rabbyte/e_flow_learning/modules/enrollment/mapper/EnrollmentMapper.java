package com.rabbyte.e_flow_learning.modules.enrollment.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.rabbyte.e_flow_learning.modules.enrollment.domain.Enrollment;
import com.rabbyte.e_flow_learning.modules.enrollment.dto.response.EnrollmentResponse;

@Mapper(componentModel = "spring")
public interface EnrollmentMapper {

    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "courseId", source = "course.id")
    @Mapping(target = "courseTitle", source = "course.title")
    @Mapping(target = "status", expression = "java(enrollment.getStatus() != null ? enrollment.getStatus().name() : null)")
    EnrollmentResponse toEnrollmentResponse(Enrollment enrollment);
}
