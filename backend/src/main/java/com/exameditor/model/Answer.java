package com.exameditor.model;

import jakarta.persistence.*;
import org.hibernate.annotations.Comment;

@Entity
@Table(name = "answer", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"submission_id", "question_id"})
})
@Comment("答案表（每份提交每题一条）")
public class Answer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Comment("答案ID")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "submission_id", nullable = false)
    @Comment("所属提交记录")
    private Submission submission;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "question_id", nullable = false)
    @Comment("对应题目")
    private Question question;

    @Column(columnDefinition = "TEXT")
    @Comment("答案内容（单选=A/B/C/D，多选=A,B,C，填空=文本，简答=文本）")
    private String value;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Submission getSubmission() { return submission; }
    public void setSubmission(Submission submission) { this.submission = submission; }
    public Question getQuestion() { return question; }
    public void setQuestion(Question question) { this.question = question; }
    public String getValue() { return value; }
    public void setValue(String value) { this.value = value; }
}
