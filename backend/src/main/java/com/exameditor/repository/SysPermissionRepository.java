package com.exameditor.repository;

import com.exameditor.model.SysPermission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SysPermissionRepository extends JpaRepository<SysPermission, Long> {
    Optional<SysPermission> findByCode(String code);
    boolean existsByCode(String code);
}
