package com.exameditor.repository;

import com.exameditor.model.LoginLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface LoginLogRepository extends JpaRepository<LoginLog, Long> {
    List<LoginLog> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);
    long countByUserId(Long userId);

    // SUPER_ADMIN: all logs, with optional username filter
    @Query("SELECT l FROM LoginLog l WHERE (:username IS NULL OR l.username LIKE %:username%) ORDER BY l.createdAt DESC")
    Page<LoginLog> searchAll(@Param("username") String username, Pageable pageable);

    // TENANT_ADMIN: only logs from same tenant
    @Query("SELECT l FROM LoginLog l WHERE l.tenantId = :tenantId AND (:username IS NULL OR l.username LIKE %:username%) ORDER BY l.createdAt DESC")
    Page<LoginLog> searchByTenant(@Param("tenantId") Long tenantId, @Param("username") String username, Pageable pageable);
}
