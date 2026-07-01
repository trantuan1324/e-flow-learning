package com.rabbyte.e_flow_learning.modules.course.repository.category;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import com.rabbyte.e_flow_learning.modules.course.domain.category.Category;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CategoryRepository extends JpaRepository<Category, Integer> {
    boolean existsByName(String name);
    boolean existsByParentId(Integer parentId);
    Optional<Category> findBySlug(String slug);

    @Query("SELECT cc.category FROM CategoryCourse cc WHERE cc.course.id = :courseId")
    List<Category> findAllByCourseId(UUID courseId);
}
