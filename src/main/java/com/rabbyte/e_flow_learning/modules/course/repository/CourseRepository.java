package com.rabbyte.e_flow_learning.modules.course.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.rabbyte.e_flow_learning.modules.course.domain.Course;

@Repository
public interface CourseRepository extends JpaRepository<Course, UUID> {
}
