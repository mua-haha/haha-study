package com.exameditor.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public class SubmitDTO {

    private Long examId;

    @Valid
    private List<AnswerDTO> answers;

    public Long getExamId() { return examId; }
    public void setExamId(Long examId) { this.examId = examId; }
    public List<AnswerDTO> getAnswers() { return answers; }
    public void setAnswers(List<AnswerDTO> answers) { this.answers = answers; }

    public static class AnswerDTO {
        @NotNull
        private Long questionId;
        private String value;

        public Long getQuestionId() { return questionId; }
        public void setQuestionId(Long questionId) { this.questionId = questionId; }
        public String getValue() { return value; }
        public void setValue(String value) { this.value = value; }
    }
}
