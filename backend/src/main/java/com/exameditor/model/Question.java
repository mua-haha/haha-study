package com.exameditor.model;

import jakarta.persistence.*;
import org.hibernate.annotations.Comment;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "question")
@Comment("题目表")
public class Question {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Comment("题目ID")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exam_id")
    @Comment("所属问卷（为空表示题库题目）")
    private Exam exam;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "creator_id")
    @Comment("创建者")
    private User creator;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tenant_id")
    @Comment("所属租户")
    private Tenant tenant;

    @Column(nullable = false)
    @Comment("排序序号")
    private Integer sortOrder = 0;

    @Column(nullable = false, length = 20)
    @Comment("题型：single/multi/judge/fill/essay/image")
    private String type;

    @Column(nullable = false, columnDefinition = "TEXT")
    @Comment("题目标题")
    private String title = "";

    @Column(length = 500)
    @Comment("题目图片URL")
    private String titleImage;

    @Column(nullable = false)
    @Comment("是否必答")
    private Boolean required = false;

    @Column(nullable = false)
    @Comment("分值")
    private Integer score = 0;

    @Comment("多选最大选择数")
    private Integer maxSelect;

    @Comment("判断题正确答案（true=正确/false=错误）")
    private Boolean correctAnswer;

    @Comment("填空/简答最大长度")
    private Integer maxLength;

    @Column(length = 100)
    @Comment("分类标签")
    private String category;

    @Column(columnDefinition = "TEXT")
    @Comment("显示条件JSON：{\"sourceQuestionSortOrder\":0,\"expectedValue\":\"A\"}，为空则始终显示")
    private String visibleCondition;

    @Column(nullable = false, updatable = false)
    @Comment("创建时间")
    private LocalDateTime createdAt = LocalDateTime.now();

    @OneToMany(mappedBy = "question", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder ASC")
    private List<Option> options = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Exam getExam() { return exam; }
    public void setExam(Exam exam) { this.exam = exam; }
    public User getCreator() { return creator; }
    public void setCreator(User creator) { this.creator = creator; }
    public Tenant getTenant() { return tenant; }
    public void setTenant(Tenant tenant) { this.tenant = tenant; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getTitleImage() { return titleImage; }
    public void setTitleImage(String titleImage) { this.titleImage = titleImage; }
    public Boolean getRequired() { return required; }
    public void setRequired(Boolean required) { this.required = required; }
    public Integer getScore() { return score; }
    public void setScore(Integer score) { this.score = score; }
    public Integer getMaxSelect() { return maxSelect; }
    public void setMaxSelect(Integer maxSelect) { this.maxSelect = maxSelect; }
    public Boolean getCorrectAnswer() { return correctAnswer; }
    public void setCorrectAnswer(Boolean correctAnswer) { this.correctAnswer = correctAnswer; }
    public Integer getMaxLength() { return maxLength; }
    public void setMaxLength(Integer maxLength) { this.maxLength = maxLength; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getVisibleCondition() { return visibleCondition; }
    public void setVisibleCondition(String visibleCondition) { this.visibleCondition = visibleCondition; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public List<Option> getOptions() { return options; }
    public void setOptions(List<Option> options) { this.options = options; }
}
