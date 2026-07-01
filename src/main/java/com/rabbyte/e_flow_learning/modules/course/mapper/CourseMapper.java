package com.rabbyte.e_flow_learning.modules.course.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import java.util.Collections;
import java.util.Set;

import com.rabbyte.e_flow_learning.modules.course.domain.Course;
import com.rabbyte.e_flow_learning.modules.course.dto.response.CourseResponse;
import com.rabbyte.e_flow_learning.modules.course.dto.response.category.CategoryResponse;

@Mapper(componentModel = "spring")
public interface CourseMapper {
    @Mapping(target = "id", source = "course.id")
    @Mapping(target = "status", expression = "java(course.getStatus() != null ? course.getStatus().name() : null)")
    @Mapping(target = "instructorId", source = "course.instructor.id")
    @Mapping(target = "categories", source = "categories")
    @Mapping(target = "createdAt", source = "course.createdAt")
    @Mapping(target = "updatedAt", source = "course.updatedAt")
    CourseResponse toCourseResponse(Course course, Set<CategoryResponse> categories);

    default CourseResponse toCourseResponse(Course course) {
        return toCourseResponse(course, Collections.emptySet());
    }
}
