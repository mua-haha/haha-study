package com.exameditor.repository;

import com.exameditor.model.OperationLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OperationLogRepository extends JpaRepository<OperationLog, Long> {
    Page<OperationLog> findByOrderByCreatedAtDesc(Pageable pageable);

    // SUPER_ADMIN: all logs, with optional filters
    @Query("SELECT o FROM OperationLog o WHERE (:action IS NULL OR o.action = :action) AND (:username IS NULL OR o.username LIKE %:username%) ORDER BY o.createdAt DESC")
    Page<OperationLog> searchAll(@Param("action") String action, @Param("username") String username, Pageable pageable);

    // TENANT_ADMIN: only logs from same tenant
    @Query("SELECT o FROM OperationLog o WHERE o.tenantId = :tenantId AND (:action IS NULL OR o.action = :action) AND (:username IS NULL OR o.username LIKE %:username%) ORDER BY o.createdAt DESC")
    Page<OperationLog> searchByTenant(@Param("tenantId") Long tenantId, @Param("action") String action, @Param("username") String username, Pageable pageable);

    // USER: only own logs
    @Query("SELECT o FROM OperationLog o WHERE o.userId = :userId AND (:action IS NULL OR o.action = :action) AND (:username IS NULL OR o.username LIKE %:username%) ORDER BY o.createdAt DESC")
    Page<OperationLog> searchByUser(@Param("userId") Long userId, @Param("action") String action, @Param("username") String username, Pageable pageable);
}
