package com.exameditor.service;

import com.exameditor.model.SysPermission;
import com.exameditor.model.SysRolePermission;
import com.exameditor.repository.SysPermissionRepository;
import com.exameditor.repository.SysRolePermissionRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class PermissionSeeder {

    private final SysPermissionRepository permissionRepo;
    private final SysRolePermissionRepository rolePermRepo;

    public PermissionSeeder(SysPermissionRepository permissionRepo,
                            SysRolePermissionRepository rolePermRepo) {
        this.permissionRepo = permissionRepo;
        this.rolePermRepo = rolePermRepo;
    }

    @PostConstruct
    @Transactional
    public void seed() {
        if (permissionRepo.count() > 0) return;

        var perms = List.of(
                new SysPermission("tenant:create", "创建租户", "创建新的租户"),
                new SysPermission("tenant:list", "查看租户", "查看租户列表"),
                new SysPermission("tenant:update", "编辑租户", "修改租户信息"),
                new SysPermission("tenant:delete", "删除租户", "删除租户"),
                new SysPermission("user:create", "创建用户", "在租户下创建用户"),
                new SysPermission("user:list", "查看用户", "查看租户用户列表"),
                new SysPermission("user:update_role", "修改角色", "修改用户角色"),
                new SysPermission("exam:list_all", "查看所有问卷", "查看所有租户的问卷"),
                new SysPermission("exam:update_any", "编辑任何问卷", "编辑不属于自己的问卷"),
                new SysPermission("exam:delete_any", "删除任何问卷", "删除不属于自己的问卷"),
                new SysPermission("exam:publish_any", "发布任何问卷", "发布不属于自己的问卷"),
                new SysPermission("exam:view_stats", "查看统计数据", "查看问卷统计数据"),
                new SysPermission("question:create", "创建题目", "创建题库题目"),
                new SysPermission("question:list", "查看题目", "查看题库列表"),
                new SysPermission("question:update", "编辑题目", "修改题库题目"),
                new SysPermission("question:delete", "删除题目", "删除题库题目")
        );
        permissionRepo.saveAll(perms);

        var mapping = List.of(
                // SUPER_ADMIN has all permissions
                new SysRolePermission("SUPER_ADMIN", "tenant:create"),
                new SysRolePermission("SUPER_ADMIN", "tenant:list"),
                new SysRolePermission("SUPER_ADMIN", "tenant:update"),
                new SysRolePermission("SUPER_ADMIN", "tenant:delete"),
                new SysRolePermission("SUPER_ADMIN", "user:create"),
                new SysRolePermission("SUPER_ADMIN", "user:list"),
                new SysRolePermission("SUPER_ADMIN", "user:update_role"),
                new SysRolePermission("SUPER_ADMIN", "exam:list_all"),
                new SysRolePermission("SUPER_ADMIN", "exam:update_any"),
                new SysRolePermission("SUPER_ADMIN", "exam:delete_any"),
                new SysRolePermission("SUPER_ADMIN", "exam:publish_any"),
                new SysRolePermission("SUPER_ADMIN", "exam:view_stats"),
                new SysRolePermission("SUPER_ADMIN", "question:create"),
                new SysRolePermission("SUPER_ADMIN", "question:list"),
                new SysRolePermission("SUPER_ADMIN", "question:update"),
                new SysRolePermission("SUPER_ADMIN", "question:delete"),

                // TENANT_ADMIN
                new SysRolePermission("TENANT_ADMIN", "user:create"),
                new SysRolePermission("TENANT_ADMIN", "user:list"),
                new SysRolePermission("TENANT_ADMIN", "exam:view_stats"),
                new SysRolePermission("TENANT_ADMIN", "question:create"),
                new SysRolePermission("TENANT_ADMIN", "question:list"),
                new SysRolePermission("TENANT_ADMIN", "question:update"),
                new SysRolePermission("TENANT_ADMIN", "question:delete"),

                // USER - basic permissions handled by ownership logic
                new SysRolePermission("USER", "exam:view_stats"),
                new SysRolePermission("USER", "question:create"),
                new SysRolePermission("USER", "question:list"),
                new SysRolePermission("USER", "question:update"),
                new SysRolePermission("USER", "question:delete")
        );
        rolePermRepo.saveAll(mapping);
    }
}
