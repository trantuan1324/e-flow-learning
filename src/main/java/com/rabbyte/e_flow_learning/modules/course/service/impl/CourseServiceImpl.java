package com.rabbyte.e_flow_learning.modules.course.service.impl;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.rabbyte.e_flow_learning.modules.course.constant.CourseStatus;
import com.rabbyte.e_flow_learning.modules.course.domain.Course;
import com.rabbyte.e_flow_learning.modules.course.domain.category.Category;
import com.rabbyte.e_flow_learning.modules.course.domain.category_course.CategoryCourse;
import com.rabbyte.e_flow_learning.modules.course.dto.request.CoursePriceRequest;
import com.rabbyte.e_flow_learning.modules.course.dto.request.CourseRequest;
import com.rabbyte.e_flow_learning.modules.course.dto.response.CourseResponse;
import com.rabbyte.e_flow_learning.modules.course.dto.response.category.CategoryResponse;
import com.rabbyte.e_flow_learning.modules.course.mapper.CourseMapper;
import com.rabbyte.e_flow_learning.modules.course.mapper.category.CategoryMapper;
import com.rabbyte.e_flow_learning.modules.course.repository.CourseRepository;
import com.rabbyte.e_flow_learning.modules.course.repository.category.CategoryRepository;
import com.rabbyte.e_flow_learning.modules.course.repository.category_course.CategoryCourseRepository;
import com.rabbyte.e_flow_learning.modules.course.service.CourseService;
import com.rabbyte.e_flow_learning.modules.user.constant.Role;
import com.rabbyte.e_flow_learning.modules.user.domain.User;
import com.rabbyte.e_flow_learning.shared.exception.ConflictException;
import com.rabbyte.e_flow_learning.shared.exception.ForbiddenException;
import com.rabbyte.e_flow_learning.shared.exception.ResourceNotFoundException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class CourseServiceImpl implements CourseService {

    private final CourseRepository courseRepository;
    private final CourseMapper courseMapper;
    private final CategoryRepository categoryRepository;
    private final CategoryCourseRepository categoryCourseRepository;
    private final CategoryMapper categoryMapper;

    @Override
    @Transactional
    public CourseResponse createCourse(CourseRequest request, User currentUser) {
        log.debug("Creating course with title: {} for instructor: {}", request.title(), currentUser.getEmail());

        Course course = Course.builder()
                .title(request.title())
                .description(request.description())
                .thumbnailUrl(request.thumbnailUrl())
                .price(request.price())
                .instructor(currentUser)
                .build();

        Course savedCourse = courseRepository.save(course);

        Set<CategoryResponse> categoryResponses = Collections.emptySet();
        log.debug("Category IDs: {}", request.categoryIds());
        if (request.categoryIds() != null) {
            List<Category> categories = categoryRepository.findAllById(request.categoryIds());
            if (categories.size() != request.categoryIds().size()) {
                throw new ResourceNotFoundException("One or more categories not found");
            }
            List<CategoryCourse> courseCategories = categories.stream().map(category -> {
                CategoryCourse cc = new CategoryCourse();
                cc.setCourse(savedCourse);
                cc.setCategory(category);
                return cc;
            }).toList();
            categoryCourseRepository.saveAll(courseCategories);
            
            categoryResponses = courseCategories.stream()
                    .map(cc -> categoryMapper.toCategoryResponse(cc.getCategory()))
                    .collect(Collectors.toSet());
        }

        return courseMapper.toCourseResponse(savedCourse, categoryResponses);
    }

    @Override
    @Transactional
    public CourseResponse updateCourse(UUID id, CourseRequest request, User currentUser) {
        log.debug("Updating course with ID: {} for user: {}", id, currentUser.getEmail());
        
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with id: " + id));

        checkOwnershipNonPublishedCourse(course, currentUser);

        if (course.getStatus() != CourseStatus.DRAFT) {
            throw new ConflictException("Course must be in DRAFT status to be updated");
        }

        course.updateDetails(request.title(), request.description(), request.thumbnailUrl(), request.price());

        Course updatedCourse = courseRepository.save(course);
        
        Set<CategoryResponse> categoryResponses;
        if (request.categoryIds() != null) {
            
            if (!request.categoryIds().isEmpty()) {
                List<Category> categories = categoryRepository.findAllById(request.categoryIds());

                if (categories.size() != request.categoryIds().size()) {
                    throw new ResourceNotFoundException("One or more categories not found");
                }
                // Replace all existing categories
                categoryCourseRepository.deleteAllByCourseId(id);

                List<CategoryCourse> courseCategories = categories.stream().map(category -> {
                    CategoryCourse cc = new CategoryCourse();
                    cc.setCourse(updatedCourse);
                    cc.setCategory(category);
                    return cc;
                }).toList();
                categoryCourseRepository.saveAll(courseCategories);
                
                categoryResponses = courseCategories.stream()
                        .map(cc -> categoryMapper.toCategoryResponse(cc.getCategory()))
                        .collect(Collectors.toSet());
            } else {
                categoryResponses = Collections.emptySet();
            }
        } else {
            // Null categoryIds means no-op: retrieve existing categories to return
            List<Category> categories = categoryCourseRepository.findAllByCourseId(id);
            categoryResponses = categories.stream()
                    .map(categoryMapper::toCategoryResponse)
                    .collect(Collectors.toSet());
        }

        return courseMapper.toCourseResponse(updatedCourse, categoryResponses);
    }

    @Override
    @Transactional
    public void deleteCourse(UUID id, User currentUser) {
        log.debug("Deleting course with ID: {} for user: {}", id, currentUser.getEmail());

        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with id: " + id));

        checkOwnershipNonPublishedCourse(course, currentUser);

        if (course.getStatus() != CourseStatus.DRAFT) {
            throw new ConflictException("Course must be in DRAFT status to be deleted");
        }

        // Direct query delete from join table without @OneToMany Cascade
        categoryCourseRepository.deleteAllByCourseId(id);

        courseRepository.delete(course);
    }

    @Override
    @Transactional
    public CourseResponse publishCourse(UUID id, User currentUser) {
        log.debug("Publishing course with ID: {} for user: {}", id, currentUser.getEmail());

        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with id: " + id));

        checkOwnershipNonPublishedCourse(course, currentUser);

        if (course.getStatus() != CourseStatus.DRAFT) {
            throw new ConflictException("Course must be in DRAFT status to be published");
        }

        course.publish();

        Course updatedCourse = courseRepository.save(course);

        List<Category> categories = categoryCourseRepository.findAllByCourseId(id);
        Set<CategoryResponse> categoryResponses = categories.stream()
                .map(categoryMapper::toCategoryResponse)
                .collect(Collectors.toSet());

        return courseMapper.toCourseResponse(updatedCourse, categoryResponses);
    }

    @Override
    @Transactional
    public CourseResponse archiveCourse(UUID id, User currentUser) {
        log.debug("Archiving course with ID: {} for user: {}", id, currentUser.getEmail());

        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with id: " + id));

        if (!course.getInstructor().getId().equals(currentUser.getId()) && currentUser.getRole() != Role.ADMIN) {
            throw new ForbiddenException("You do not have permission to archive this course");
        }

        if (course.getStatus() != CourseStatus.PUBLISHED) {
            throw new ConflictException("Course must be in PUBLISHED status to be archived");
        }

        course.archive();
        Course updatedCourse = courseRepository.save(course);

        List<Category> categories = categoryCourseRepository.findAllByCourseId(id);
        Set<CategoryResponse> categoryResponses = categories.stream()
                .map(categoryMapper::toCategoryResponse)
                .collect(Collectors.toSet());

        return courseMapper.toCourseResponse(updatedCourse, categoryResponses);
    }

    @Override
    @Transactional
    public CourseResponse updateCoursePrice(UUID id, CoursePriceRequest request, User currentUser) {
        log.debug("Updating price for course ID: {} to {} by user: {}", id, request.price(), currentUser.getEmail());

        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with id: " + id));

        boolean isOwner = course.getInstructor().getId().equals(currentUser.getId());
        boolean isAdmin = currentUser.getRole() == Role.ADMIN;
        if (!isOwner && !isAdmin) {
            throw new ResourceNotFoundException("Course not found with id: " + id);
        }

        course.updatePrice(request.price());

        Course updatedCourse = courseRepository.save(course);

        List<Category> categories = categoryCourseRepository.findAllByCourseId(id);
        Set<CategoryResponse> categoryResponses = categories.stream()
                .map(categoryMapper::toCategoryResponse)
                .collect(Collectors.toSet());

        return courseMapper.toCourseResponse(updatedCourse, categoryResponses);
    }

    @Override
    public CourseResponse getCourseById(UUID id, User currentUser) {
        log.debug("Fetching course details for ID: {}", id);

        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with id: " + id));

        if (course.getStatus() != CourseStatus.PUBLISHED) {
            if (currentUser == null) {
                throw new ResourceNotFoundException("Course not found with id: " + id);
            }
            if (!course.getInstructor().getId().equals(currentUser.getId()) && currentUser.getRole() != Role.ADMIN) {
                throw new ResourceNotFoundException("Course not found with id: " + id);
            }
        }

        List<Category> categories = categoryCourseRepository.findAllByCourseId(id);
        Set<CategoryResponse> categoryResponses = categories.stream()
                .map(categoryMapper::toCategoryResponse)
                .collect(Collectors.toSet());

        return courseMapper.toCourseResponse(course, categoryResponses);
    }

    @Override
    public Page<CourseResponse> getPublishedCourses(Pageable pageable) {
        log.debug("Fetching published courses with pagination: {}", pageable);
        Page<Course> coursePage = courseRepository.findAllByStatus(CourseStatus.PUBLISHED, pageable);
        return mapCoursePageToResponsePage(coursePage);
    }

    @Override
    public Page<CourseResponse> getInstructorCourses(Pageable pageable, User currentUser) {
        log.debug("Fetching courses for instructor: {} with pagination: {}", currentUser.getEmail(), pageable);
        Page<Course> coursePage = courseRepository.findAllByInstructorId(currentUser.getId(), pageable);
        return mapCoursePageToResponsePage(coursePage);
    }

    @Override
    public Page<CourseResponse> getCoursesByCategorySlug(String slug, Pageable pageable) {
        log.debug("Fetching published courses by category slug: {} with pagination: {}", slug, pageable);
        
        if (categoryRepository.findBySlug(slug).isEmpty()) {
            throw new ResourceNotFoundException("Category not found with slug: " + slug);
        }
        
        Page<Course> coursePage = courseRepository.findAllByCategorySlug(slug, pageable);
        return mapCoursePageToResponsePage(coursePage);
    }

    private Page<CourseResponse> mapCoursePageToResponsePage(Page<Course> coursePage) {
        if (coursePage.isEmpty()) {
            return coursePage.map(course -> courseMapper.toCourseResponse(course, Collections.emptySet()));
        }

        List<UUID> courseIds = coursePage.getContent().stream()
                .map(Course::getId)
                .toList();

        List<CategoryCourse> categoryCourses = categoryCourseRepository.findAllByCourseIdIn(courseIds);

        Map<UUID, Set<CategoryResponse>> courseCategoriesMap = categoryCourses.stream()
                .collect(Collectors.groupingBy(
                        cc -> cc.getCourse().getId(),
                        Collectors.mapping(
                                cc -> categoryMapper.toCategoryResponse(cc.getCategory()),
                                Collectors.toSet()
                        )
                ));

        return coursePage.map(course -> {
            Set<CategoryResponse> categories = courseCategoriesMap.getOrDefault(
                    course.getId(),
                    Collections.emptySet()
            );
            return courseMapper.toCourseResponse(course, categories);
        });
    }

    private void checkOwnershipNonPublishedCourse(Course course, User currentUser) {
        if (!course.getInstructor().getId().equals(currentUser.getId())) {
            throw new ResourceNotFoundException("Course not found with id: " + course.getId());
        }
    }
}
