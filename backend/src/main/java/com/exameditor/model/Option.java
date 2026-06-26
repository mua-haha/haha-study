package com.exameditor.model;

import jakarta.persistence.*;
import org.hibernate.annotations.Comment;

@Entity
@Table(name = "question_option")
@Comment("题目选项表")
public class Option {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Comment("选项ID")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "question_id", nullable = false)
    @Comment("所属题目")
    private Question question;

    @Column(nullable = false)
    @Comment("排序序号")
    private Integer sortOrder = 0;

    @Column(length = 10)
    @Comment("选项标签（A/B/C/D...）")
    private String label;

    @Column(nullable = false, columnDefinition = "TEXT")
    @Comment("选项文本内容")
    private String text = "";

    @Column(length = 500)
    @Comment("选项图片URL")
    private String image;

    @Comment("跳转目标题目 sortOrder，为空则顺序下一题")
    private Integer jumpTo;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Question getQuestion() { return question; }
    public void setQuestion(Question question) { this.question = question; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    public String getImage() { return image; }
    public void setImage(String image) { this.image = image; }
    public Integer getJumpTo() { return jumpTo; }
    public void setJumpTo(Integer jumpTo) { this.jumpTo = jumpTo; }
}
