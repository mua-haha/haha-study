package com.exameditor.dto;

import java.util.Map;

public class ExamStatsDTO {
    private long submissionCount;
    private Map<Long, QuestionStats> questionStats;

    public long getSubmissionCount() { return submissionCount; }
    public void setSubmissionCount(long submissionCount) { this.submissionCount = submissionCount; }
    public Map<Long, QuestionStats> getQuestionStats() { return questionStats; }
    public void setQuestionStats(Map<Long, QuestionStats> questionStats) { this.questionStats = questionStats; }

    public static class QuestionStats {
        private long answerCount;
        private Map<String, Long> distribution;

        public long getAnswerCount() { return answerCount; }
        public void setAnswerCount(long answerCount) { this.answerCount = answerCount; }
        public Map<String, Long> getDistribution() { return distribution; }
        public void setDistribution(Map<String, Long> distribution) { this.distribution = distribution; }
    }
}
