package com.exameditor.model;

import jakarta.persistence.*;
import org.hibernate.annotations.Comment;
import java.time.LocalDateTime;

@Entity
@Table(name = "operation_log")
@Comment("操作日志表")
public class OperationLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Comment("日志ID")
    private Long id;

    @Column(nullable = false)
    @Comment("操作用户ID")
    private Long userId;

    @Column(length = 50)
    @Comment("操作用户名")
    private String username;

    @Column(nullable = false, length = 50)
    @Comment("操作类型（如 user:create, exam:delete）")
    private String action;

    @Column(length = 50)
    @Comment("操作目标类型（如 user, exam, tenant）")
    private String targetType;

    @Comment("操作目标ID")
    private Long targetId;

    @Column(columnDefinition = "TEXT")
    @Comment("操作详情描述")
    private String detail;

    @Column(length = 50)
    @Comment("操作IP地址")
    private String ip;

    @Comment("操作者所属租户ID")
    private Long tenantId;

    @Column(nullable = false, updatable = false)
    @Comment("操作时间")
    private LocalDateTime createdAt = LocalDateTime.now();

    public OperationLog() {}

    public OperationLog(Long userId, String username, String action, String targetType, Long targetId, String detail, String ip, Long tenantId) {
        this.userId = userId;
        this.username = username;
        this.action = action;
        this.targetType = targetType;
        this.targetId = targetId;
        this.detail = detail;
        this.ip = ip;
        this.tenantId = tenantId;
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public String getUsername() { return username; }
    public String getAction() { return action; }
    public String getTargetType() { return targetType; }
    public Long getTargetId() { return targetId; }
    public String getDetail() { return detail; }
    public String getIp() { return ip; }
    public Long getTenantId() { return tenantId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
