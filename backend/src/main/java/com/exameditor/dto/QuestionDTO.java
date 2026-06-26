package com.exameditor.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.List;

public class QuestionDTO {

    private Long id;
    @NotBlank(message = "题目类型不能为空")
    private String type;
    @NotBlank(message = "题目标题不能为空")
    private String title;
    private String titleImage;
    private Boolean required;
    private Integer score;
    private Integer sortOrder;
    private Integer maxSelect;
    private Boolean correctAnswer;
    private Integer maxLength;
    private String category;
    private Boolean saveToBank;
    private String visibleCondition;
    private Long creatorId;
    private String creatorName;
    private String createdAt;
    private List<OptionDTO> options;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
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
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    public Integer getMaxSelect() { return maxSelect; }
    public void setMaxSelect(Integer maxSelect) { this.maxSelect = maxSelect; }
    public Boolean getCorrectAnswer() { return correctAnswer; }
    public void setCorrectAnswer(Boolean correctAnswer) { this.correctAnswer = correctAnswer; }
    public Integer getMaxLength() { return maxLength; }
    public void setMaxLength(Integer maxLength) { this.maxLength = maxLength; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public Boolean getSaveToBank() { return saveToBank; }
    public void setSaveToBank(Boolean saveToBank) { this.saveToBank = saveToBank; }
    public String getVisibleCondition() { return visibleCondition; }
    public void setVisibleCondition(String visibleCondition) { this.visibleCondition = visibleCondition; }
    public Long getCreatorId() { return creatorId; }
    public void setCreatorId(Long creatorId) { this.creatorId = creatorId; }
    public String getCreatorName() { return creatorName; }
    public void setCreatorName(String creatorName) { this.creatorName = creatorName; }
    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
    public List<OptionDTO> getOptions() { return options; }
    public void setOptions(List<OptionDTO> options) { this.options = options; }
}
