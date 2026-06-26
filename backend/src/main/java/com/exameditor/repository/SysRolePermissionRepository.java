package com.exameditor.repository;

import com.exameditor.model.SysRolePermission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface SysRolePermissionRepository extends JpaRepository<SysRolePermission, Long> {
    List<SysRolePermission> findByRoleName(String roleName);
    boolean existsByRoleNameAndPermissionCode(String roleName, String permissionCode);

    @Modifying
    @Transactional
    @Query("DELETE FROM SysRolePermission rp WHERE rp.roleName = :roleName")
    void deleteByRoleName(String roleName);
}
