package com.exameditor.model;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.Comment;
import java.time.LocalDateTime;

@Entity
@Table(name = "message", indexes = {
    @Index(name = "idx_message_user_id", columnList = "user_id"),
    @Index(name = "idx_message_tenant_id", columnList = "tenant_id"),
    @Index(name = "idx_message_read_status", columnList = "is_read"),
    @Index(name = "idx_message_created_at", columnList = "created_at")
})
@Comment("系统消息")
public class Message {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    @Comment("接收用户")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tenant_id")
    @Comment("租户")
    private Tenant tenant;

    @Column(nullable = false, length = 50)
    @Comment("消息类型: info/warning/success/error")
    private String type;

    @Column(nullable = false, length = 200)
    @Comment("消息标题")
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    @Comment("消息内容")
    private String content;

    @Column(name = "is_read", nullable = false)
    @Comment("是否已读")
    private boolean read = false;

    @Column(length = 50)
    @Comment("关联类型: exam/submission/user/system")
    private String refType;

    @Comment("关联ID")
    private Long refId;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    @Comment("创建时间")
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public Tenant getTenant() { return tenant; }
    public void setTenant(Tenant tenant) { this.tenant = tenant; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public boolean isRead() { return read; }
    public void setRead(boolean read) { this.read = read; }
    public String getRefType() { return refType; }
    public void setRefType(String refType) { this.refType = refType; }
    public Long getRefId() { return refId; }
    public void setRefId(Long refId) { this.refId = refId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
