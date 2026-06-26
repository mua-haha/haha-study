package com.exameditor.model;

import jakarta.persistence.*;
import org.hibernate.annotations.Comment;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "exam")
@Comment("问卷/考试表")
public class Exam {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Comment("问卷ID")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "creator_id", nullable = false)
    @Comment("创建者")
    private User creator;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tenant_id")
    @Comment("所属租户")
    private Tenant tenant;

    @Column(nullable = false, length = 255)
    @Comment("问卷标题")
    private String title;

    @Column(columnDefinition = "TEXT")
    @Comment("问卷描述")
    private String description;

    @Column(nullable = false, length = 20)
    @Comment("状态：draft/published/closed")
    private String status = "draft";

    @Column(nullable = false, length = 20)
    @Comment("可见性：PUBLIC/TENANT/PRIVATE")
    private String visibility = "PRIVATE";

    @Column(nullable = false, length = 20)
    @Comment("类型：survey/exam/vote/assessment/registration")
    private String type = "survey";

    @Comment("截止时间")
    private LocalDateTime deadline;

    @Column(nullable = false, updatable = false)
    @Comment("创建时间")
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(nullable = false)
    @Comment("更新时间")
    private LocalDateTime updatedAt = LocalDateTime.now();

    @OneToMany(mappedBy = "exam", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder ASC")
    private List<Question> questions = new ArrayList<>();

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public User getCreator() { return creator; }
    public void setCreator(User creator) { this.creator = creator; }
    public Tenant getTenant() { return tenant; }
    public void setTenant(Tenant tenant) { this.tenant = tenant; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getVisibility() { return visibility; }
    public void setVisibility(String visibility) { this.visibility = visibility; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public LocalDateTime getDeadline() { return deadline; }
    public void setDeadline(LocalDateTime deadline) { this.deadline = deadline; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public List<Question> getQuestions() { return questions; }
    public void setQuestions(List<Question> questions) { this.questions = questions; }
}
