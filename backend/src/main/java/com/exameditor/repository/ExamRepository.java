package com.exameditor.repository;

import com.exameditor.model.Exam;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ExamRepository extends JpaRepository<Exam, Long> {

    @EntityGraph(attributePaths = {"creator", "tenant"})
    Page<Exam> findByCreatorIdOrderByCreatedAtDesc(Long creatorId, Pageable pageable);

    @EntityGraph(attributePaths = {"creator", "tenant"})
    Page<Exam> findByCreatorIdAndStatusOrderByCreatedAtDesc(Long creatorId, String status, Pageable pageable);

    @EntityGraph(attributePaths = {"creator", "tenant"})
    Page<Exam> findByStatusAndVisibilityOrderByCreatedAtDesc(String status, String visibility, Pageable pageable);

    @EntityGraph(attributePaths = {"creator", "tenant"})
    @Query("SELECT e FROM Exam e WHERE e.tenant.id = :tenantId AND e.visibility = 'TENANT' AND e.status = 'published' ORDER BY e.createdAt DESC")
    List<Exam> findTenantVisible(@Param("tenantId") Long tenantId);

    @EntityGraph(attributePaths = {"creator", "tenant"})
    @Query("SELECT e FROM Exam e WHERE e.tenant.id = :tenantId AND e.visibility = 'TENANT' AND e.status = 'published' AND e.id = :examId")
    Optional<Exam> findTenantVisibleById(@Param("tenantId") Long tenantId, @Param("examId") Long examId);

    @EntityGraph(attributePaths = {"creator", "tenant"})
    Page<Exam> findByTenantIdOrderByCreatedAtDesc(Long tenantId, Pageable pageable);

    @EntityGraph(attributePaths = {"creator", "tenant"})
    Page<Exam> findByTenantIdAndStatusOrderByCreatedAtDesc(Long tenantId, String status, Pageable pageable);

    @EntityGraph(attributePaths = {"creator", "tenant"})
    List<Exam> findByStatus(String status);

    @EntityGraph(attributePaths = {"creator", "tenant"})
    Page<Exam> findByStatusOrderByCreatedAtDesc(String status, Pageable pageable);

    @EntityGraph(attributePaths = {"creator", "tenant"})
    List<Exam> findByTenantIdOrderByCreatedAtDesc(Long tenantId);

    @EntityGraph(attributePaths = {"creator", "tenant"})
    List<Exam> findByCreatorIdOrderByCreatedAtDesc(Long creatorId);
}
