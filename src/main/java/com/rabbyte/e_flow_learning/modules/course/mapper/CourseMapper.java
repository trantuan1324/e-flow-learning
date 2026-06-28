package com.rabbyte.e_flow_learning.modules.course.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.rabbyte.e_flow_learning.modules.course.domain.Course;
import com.rabbyte.e_flow_learning.modules.course.dto.response.CourseResponse;

@Mapper(componentModel = "spring")
public interface CourseMapper {
    @Mapping(target = "id", expression = "java(course.getId() != null ? course.getId().toString() : null)")
    @Mapping(target = "status", expression = "java(course.getStatus() != null ? course.getStatus().name() : null)")
    @Mapping(target = "instructorId", expression = "java(course.getUser() != null && course.getUser().getId() != null ? course.getUser().getId().toString() : null)")
    CourseResponse toCourseResponse(Course course);
}
