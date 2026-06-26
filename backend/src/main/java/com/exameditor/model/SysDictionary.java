package com.exameditor.model;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.Comment;
import org.hibernate.annotations.UpdateTimestamp;
import java.time.LocalDateTime;

@Entity
@Table(name = "sys_dictionary", indexes = {
    @Index(name = "idx_dict_category", columnList = "category"),
    @Index(name = "idx_dict_code", columnList = "code")
})
@Comment("数据字典")
public class SysDictionary {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    @Comment("字典分类编码，如 education, gender")
    private String category;

    @Column(nullable = false, length = 100)
    @Comment("字典项编码，如 high_school, bachelor")
    private String code;

    @Column(nullable = false, length = 200)
    @Comment("字典项名称，如 高中、本科")
    private String label;

    @Column(nullable = false)
    @Comment("排序")
    private Integer sortOrder = 0;

    @Column(nullable = false)
    @Comment("是否启用")
    private boolean enabled = true;

    @Column(length = 500)
    @Comment("备注")
    private String remark;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
