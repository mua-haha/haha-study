package com.exameditor.model;

import jakarta.persistence.*;
import org.hibernate.annotations.Comment;

@Entity
@Table(name = "sys_permission")
@Comment("系统权限表")
public class SysPermission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Comment("权限ID")
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    @Comment("权限编码（如 user:list, exam:create）")
    private String code;

    @Column(length = 100)
    @Comment("权限名称")
    private String name;

    @Column(length = 255)
    @Comment("权限描述")
    private String description;

    public SysPermission() {}

    public SysPermission(String code, String name, String description) {
        this.code = code;
        this.name = name;
        this.description = description;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
