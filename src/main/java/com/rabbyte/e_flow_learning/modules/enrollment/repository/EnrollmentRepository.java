package com.rabbyte.e_flow_learning.modules.enrollment.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.rabbyte.e_flow_learning.modules.enrollment.domain.Enrollment;

@Repository
public interface EnrollmentRepository extends JpaRepository<Enrollment, UUID> {
    @Query("SELECT e FROM Enrollment e " +
           "JOIN FETCH e.course " +
           "WHERE e.id = :id")
    Optional<Enrollment> findByIdWithAssociations(@Param("id") UUID id);

    @Query(value = "SELECT e FROM Enrollment e " +
                   "JOIN FETCH e.course " +
                   "WHERE e.user.id = :userId",
           countQuery = "SELECT count(e) FROM Enrollment e WHERE e.user.id = :userId")
    Page<Enrollment> findAllByUserIdWithAssociations(@Param("userId") UUID userId, Pageable pageable);
}
