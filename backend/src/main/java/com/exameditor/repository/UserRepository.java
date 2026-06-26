package com.exameditor.repository;

import com.exameditor.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    boolean existsByUsername(String username);
    List<User> findByTenantIdOrderByCreatedAtDesc(Long tenantId);
    long countByTenantId(Long tenantId);

    // SUPER_ADMIN: search all
    @Query("SELECT u FROM User u WHERE (:search IS NULL OR u.username LIKE %:search% OR u.nickname LIKE %:search%) AND (:role IS NULL OR u.role = :role) ORDER BY u.createdAt DESC")
    Page<User> searchAll(@Param("search") String search, @Param("role") String role, Pageable pageable);

    // TENANT_ADMIN: search within tenant
    @Query("SELECT u FROM User u WHERE u.tenant.id = :tenantId AND (:search IS NULL OR u.username LIKE %:search% OR u.nickname LIKE %:search%) AND (:role IS NULL OR u.role = :role) ORDER BY u.createdAt DESC")
    Page<User> searchByTenant(@Param("tenantId") Long tenantId, @Param("search") String search, @Param("role") String role, Pageable pageable);

    long countByTenantIdAndEnabled(Long tenantId, boolean enabled);
}
