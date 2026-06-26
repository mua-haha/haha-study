package com.exameditor.dto;

public class OptionDTO {

    private Long id;
    private String label;
    private String text;
    private String image;
    private Integer sortOrder;
    private Integer jumpTo;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    public String getImage() { return image; }
    public void setImage(String image) { this.image = image; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    public Integer getJumpTo() { return jumpTo; }
    public void setJumpTo(Integer jumpTo) { this.jumpTo = jumpTo; }
}
