package com.exameditor.model;

import jakarta.persistence.*;
import org.hibernate.annotations.Comment;
import java.time.LocalDateTime;

@Entity
@Table(name = "login_log")
@Comment("登录日志表")
public class LoginLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Comment("日志ID")
    private Long id;

    @Comment("用户ID")
    private Long userId;

    @Column(length = 50)
    @Comment("用户名")
    private String username;

    @Column(length = 50)
    @Comment("登录IP")
    private String ip;

    @Column(length = 20)
    @Comment("登录状态：SUCCESS/FAILED")
    private String status;

    @Comment("用户所属租户ID")
    private Long tenantId;

    @Column(nullable = false, updatable = false)
    @Comment("登录时间")
    private LocalDateTime createdAt = LocalDateTime.now();

    public LoginLog() {}

    public LoginLog(Long userId, String username, String ip, String status, Long tenantId) {
        this.userId = userId;
        this.username = username;
        this.ip = ip;
        this.status = status;
        this.tenantId = tenantId;
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getIp() { return ip; }
    public void setIp(String ip) { this.ip = ip; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
