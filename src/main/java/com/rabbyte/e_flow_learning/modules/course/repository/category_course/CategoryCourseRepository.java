package com.rabbyte.e_flow_learning.modules.course.repository.category_course;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.rabbyte.e_flow_learning.modules.course.domain.category.Category;
import com.rabbyte.e_flow_learning.modules.course.domain.category_course.CategoryCourse;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
public interface CategoryCourseRepository extends JpaRepository<CategoryCourse, Long> {
    @Modifying
    @Query("DELETE FROM CategoryCourse cc WHERE cc.course.id = :courseId")
    void deleteAllByCourseId(UUID courseId);

    @Modifying
    @Query("DELETE FROM CategoryCourse cc WHERE cc.category.id = :categoryId")
    void deleteAllByCategoryId(Integer categoryId);

    boolean existsByCategoryId(Integer categoryId);

    @Query("SELECT cc FROM CategoryCourse cc JOIN FETCH cc.category WHERE cc.course.id IN :courseIds")
    List<CategoryCourse> findAllByCourseIdIn(Collection<UUID> courseIds);

    @Query("SELECT cc.category FROM CategoryCourse cc WHERE cc.course.id = :courseId")
    List<Category> findAllByCourseId(UUID courseId);
}
