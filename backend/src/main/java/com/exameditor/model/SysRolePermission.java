package com.exameditor.model;

import jakarta.persistence.*;
import org.hibernate.annotations.Comment;

@Entity
@Table(name = "sys_role_permission", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"role_name", "permission_code"})
})
@Comment("角色权限关联表")
public class SysRolePermission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Comment("记录ID")
    private Long id;

    @Column(name = "role_name", nullable = false, length = 20)
    @Comment("角色名称（SUPER_ADMIN/TENANT_ADMIN/USER）")
    private String roleName;

    @Column(name = "permission_code", nullable = false, length = 50)
    @Comment("权限编码")
    private String permissionCode;

    public SysRolePermission() {}

    public SysRolePermission(String roleName, String permissionCode) {
        this.roleName = roleName;
        this.permissionCode = permissionCode;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getRoleName() { return roleName; }
    public void setRoleName(String roleName) { this.roleName = roleName; }
    public String getPermissionCode() { return permissionCode; }
    public void setPermissionCode(String permissionCode) { this.permissionCode = permissionCode; }
}
