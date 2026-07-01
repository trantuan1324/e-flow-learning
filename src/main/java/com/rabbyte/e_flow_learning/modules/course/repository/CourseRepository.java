package com.rabbyte.e_flow_learning.modules.course.repository;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.rabbyte.e_flow_learning.modules.course.constant.CourseStatus;
import com.rabbyte.e_flow_learning.modules.course.domain.Course;

@Repository
public interface CourseRepository extends JpaRepository<Course, UUID> {
    Page<Course> findAllByStatus(CourseStatus status, Pageable pageable);
    Page<Course> findAllByInstructorId(UUID instructorId, Pageable pageable);

    @Query("SELECT cc.course FROM CategoryCourse cc WHERE cc.category.slug = :slug AND cc.course.status = 'PUBLISHED'")
    Page<Course> findAllByCategorySlug(String slug, Pageable pageable);
}
