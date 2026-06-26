package com.exameditor.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import org.hibernate.annotations.Comment;
import java.time.LocalDateTime;

@Entity
@Table(name = "app_user")
@Comment("用户表")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Comment("用户ID")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tenant_id")
    @Comment("所属租户")
    private Tenant tenant;

    @Column(nullable = false, unique = true, length = 50)
    @Comment("用户名")
    private String username;

    @Column(nullable = false, length = 255)
    @JsonIgnore
    @Comment("密码哈希")
    private String password;

    @Column(length = 100)
    @Comment("昵称")
    private String nickname;

    @Column(nullable = false, length = 20)
    @Comment("角色：SUPER_ADMIN/TENANT_ADMIN/USER")
    private String role = "USER";

    @Column(nullable = false)
    @Comment("是否启用")
    private boolean enabled = true;

    @Column(nullable = false, updatable = false)
    @Comment("创建时间")
    private LocalDateTime createdAt = LocalDateTime.now();

    public User() {}

    public User(Tenant tenant, String username, String password, String nickname, String role) {
        this.tenant = tenant;
        this.username = username;
        this.password = password;
        this.nickname = nickname;
        this.role = role;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Tenant getTenant() { return tenant; }
    public void setTenant(Tenant tenant) { this.tenant = tenant; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public boolean getEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
