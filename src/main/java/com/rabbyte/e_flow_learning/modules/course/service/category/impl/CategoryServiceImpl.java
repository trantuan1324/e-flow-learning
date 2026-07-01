package com.rabbyte.e_flow_learning.modules.course.service.category.impl;

import java.text.Normalizer;
import java.util.Locale;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.rabbyte.e_flow_learning.modules.course.domain.category.Category;
import com.rabbyte.e_flow_learning.modules.course.dto.request.category.CategoryRequest;
import com.rabbyte.e_flow_learning.modules.course.dto.response.category.CategoryResponse;
import com.rabbyte.e_flow_learning.modules.course.mapper.category.CategoryMapper;
import com.rabbyte.e_flow_learning.modules.course.repository.category.CategoryRepository;
import com.rabbyte.e_flow_learning.modules.course.repository.category_course.CategoryCourseRepository;
import com.rabbyte.e_flow_learning.modules.course.service.category.CategoryService;
import com.rabbyte.e_flow_learning.shared.exception.ConflictException;
import com.rabbyte.e_flow_learning.shared.exception.ResourceNotFoundException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final CategoryCourseRepository categoryCourseRepository;
    private final CategoryMapper categoryMapper;

    @Override
    @Transactional
    public CategoryResponse createCategory(CategoryRequest request) {
        log.debug("Creating category with name: {}", request.name());

        if (categoryRepository.existsByName(request.name())) {
            throw new ConflictException("Category name already exists: " + request.name());
        }

        Category category = new Category();
        category.setName(request.name());
        category.setSlug(slugify(request.name()));

        if (request.parentId() != null) {
            Category parent = categoryRepository.findById(request.parentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Parent category not found with id: " + request.parentId()));
            category.setParent(parent);
        }

        Category savedCategory = categoryRepository.save(category);
        return categoryMapper.toCategoryResponse(savedCategory);
    }

    @Override
    @Transactional
    public CategoryResponse updateCategory(Integer id, CategoryRequest request) {
        log.debug("Updating category with id: {}, new name: {}", id, request.name());

        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + id));

        if (!category.getName().equals(request.name()) && categoryRepository.existsByName(request.name())) {
            throw new ConflictException("Category name already exists: " + request.name());
        }

        if (request.parentId() != null) {
            checkCircularDependency(id, request.parentId());
            Category parent = categoryRepository.findById(request.parentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Parent category not found with id: " + request.parentId()));
            category.setParent(parent);
        } else {
            category.setParent(null);
        }

        category.setName(request.name());
        category.setSlug(slugify(request.name()));

        Category updatedCategory = categoryRepository.save(category);
        return categoryMapper.toCategoryResponse(updatedCategory);
    }

    @Override
    @Transactional
    public void deleteCategory(Integer id) {
        log.debug("Deleting category with id: {}", id);

        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + id));

        if (categoryRepository.existsByParentId(id)) {
            throw new ConflictException("Cannot delete category because it has subcategories");
        }

        // Clean up join table records first
        categoryCourseRepository.deleteAllByCategoryId(id);

        categoryRepository.delete(category);
    }

    @Override
    public CategoryResponse getCategoryById(Integer id) {
        log.debug("Fetching category by id: {}", id);
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + id));
        return categoryMapper.toCategoryResponse(category);
    }

    @Override
    public Page<CategoryResponse> getAllCategories(Pageable pageable) {
        log.debug("Fetching all categories with pagination: {}", pageable);
        return categoryRepository.findAll(pageable)
                .map(categoryMapper::toCategoryResponse);
    }

    private String slugify(String input) {
        if (input == null || input.isBlank()) {
            return "";
        }
        String normalized = Normalizer.normalize(input, Normalizer.Form.NFD);
        return normalized.replaceAll("\\p{M}", "") // remove accents
                .toLowerCase(Locale.ENGLISH)
                .replaceAll("[^a-z0-9\\s-]", "") // remove special chars
                .replaceAll("\\s+", "-") // replace spaces with hyphens
                .replaceAll("-+", "-") // remove multiple consecutive hyphens
                .replaceAll("^-|-$", ""); // remove leading/trailing hyphens
    }

    private void checkCircularDependency(Integer categoryId, Integer parentId) {
        if (parentId == null) {
            return;
        }
        if (categoryId != null && categoryId.equals(parentId)) {
            throw new ConflictException("A category cannot be its own parent");
        }
        Category parent = categoryRepository.findById(parentId)
                .orElseThrow(() -> new ResourceNotFoundException("Parent category not found with id: " + parentId));
        Category current = parent.getParent();
        while (current != null) {
            if (categoryId != null && current.getId().equals(categoryId)) {
                throw new ConflictException("Circular dependency detected in category hierarchy");
            }
            current = current.getParent();
        }
    }
}
