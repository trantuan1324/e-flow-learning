package com.rabbyte.e_flow_learning.modules.course.controller.category;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.rabbyte.e_flow_learning.modules.course.dto.request.category.CategoryRequest;
import com.rabbyte.e_flow_learning.modules.course.dto.response.CourseResponse;
import com.rabbyte.e_flow_learning.modules.course.dto.response.category.CategoryResponse;
import com.rabbyte.e_flow_learning.modules.course.service.category.CategoryService;
import com.rabbyte.e_flow_learning.modules.course.service.CourseService;
import com.rabbyte.e_flow_learning.shared.response.ApiResponse;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/categories")
public class CategoryController {

    private final CategoryService categoryService;
    private final CourseService courseService;

    @PostMapping
    @PreAuthorize("hasAuthority('ADMIN')")
    public ApiResponse<CategoryResponse> createCategory(@Valid @RequestBody CategoryRequest request) {
        CategoryResponse response = categoryService.createCategory(request);
        return ApiResponse.success("Category created successfully", response);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ApiResponse<CategoryResponse> updateCategory(
            @PathVariable Integer id,
            @Valid @RequestBody CategoryRequest request
    ) {
        CategoryResponse response = categoryService.updateCategory(id, request);
        return ApiResponse.success("Category updated successfully", response);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCategory(@PathVariable Integer id) {
        categoryService.deleteCategory(id);
    }

    @GetMapping
    public ApiResponse<Page<CategoryResponse>> getAllCategories(Pageable pageable) {
        Page<CategoryResponse> response = categoryService.getAllCategories(pageable);
        return ApiResponse.success("Categories retrieved successfully", response);
    }

    @GetMapping("/{id}")
    public ApiResponse<CategoryResponse> getCategoryById(@PathVariable Integer id) {
        CategoryResponse response = categoryService.getCategoryById(id);
        return ApiResponse.success("Category retrieved successfully", response);
    }

    @GetMapping("/slug/{slug}")
    public ApiResponse<Page<CourseResponse>> getCoursesByCategorySlug(
            @PathVariable String slug,
            Pageable pageable
    ) {
        Page<CourseResponse> response = courseService.getCoursesByCategorySlug(slug, pageable);
        return ApiResponse.success("Courses retrieved successfully for category slug: " + slug, response);
    }
}
