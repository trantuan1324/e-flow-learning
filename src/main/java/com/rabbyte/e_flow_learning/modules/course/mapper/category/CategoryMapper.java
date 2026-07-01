package com.rabbyte.e_flow_learning.modules.course.mapper.category;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import com.rabbyte.e_flow_learning.modules.course.domain.category.Category;
import com.rabbyte.e_flow_learning.modules.course.dto.response.category.CategoryResponse;

@Mapper(componentModel = "spring")
public interface CategoryMapper {
    @Mapping(target = "parentId", source = "parent.id")
    @Mapping(target = "parentName", source = "parent.name")
    CategoryResponse toCategoryResponse(Category category);
}
