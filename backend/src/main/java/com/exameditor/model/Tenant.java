package com.exameditor.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import org.hibernate.annotations.Comment;
import java.time.LocalDateTime;

@Entity
@Table(name = "tenant")
@Comment("租户表")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class Tenant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Comment("租户ID")
    private Long id;

    @Column(nullable = false, length = 100)
    @Comment("租户名称")
    private String name;

    @Column(nullable = false, unique = true, length = 50)
    @Comment("租户编码")
    private String code;

    @Column(nullable = false)
    @Comment("是否启用")
    private boolean enabled = true;

    @Column(nullable = false, updatable = false)
    @Comment("创建时间")
    private LocalDateTime createdAt = LocalDateTime.now();

    public Tenant() {}

    public Tenant(String name, String code) {
        this.name = name;
        this.code = code;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public boolean getEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
