package com.rabbyte.e_flow_learning.modules.course.service.category;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import com.rabbyte.e_flow_learning.modules.course.dto.request.category.CategoryRequest;
import com.rabbyte.e_flow_learning.modules.course.dto.response.category.CategoryResponse;

public interface CategoryService {
    CategoryResponse createCategory(CategoryRequest request);
    CategoryResponse updateCategory(Integer id, CategoryRequest request);
    void deleteCategory(Integer id);
    CategoryResponse getCategoryById(Integer id);
    Page<CategoryResponse> getAllCategories(Pageable pageable);
}
