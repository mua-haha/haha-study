package com.exameditor.service;

import com.exameditor.dto.ExamStatsDTO;
import com.exameditor.dto.SubmitDTO;
import com.exameditor.model.*;
import com.exameditor.repository.*;
import com.exameditor.config.RateLimiter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import java.util.*;
import java.time.LocalDateTime;
import java.util.stream.Collectors;

@Service
public class SubmissionService {

    private static final Logger log = LoggerFactory.getLogger(SubmissionService.class);

    private final ExamRepository examRepository;
    private final SubmissionRepository submissionRepository;
    private final AnswerRepository answerRepository;
    private final MessageService messageService;
    private final RateLimiter rateLimiter;

    public SubmissionService(ExamRepository examRepository,
                             SubmissionRepository submissionRepository,
                             AnswerRepository answerRepository,
                             MessageService messageService,
                             RateLimiter rateLimiter) {
        this.examRepository = examRepository;
        this.submissionRepository = submissionRepository;
        this.answerRepository = answerRepository;
        this.messageService = messageService;
        this.rateLimiter = rateLimiter;
    }

    @Transactional
    public Submission submit(Long examId, SubmitDTO dto, Long userId, String role, Long tenantId) {
        // Rate limiting: 3 second cooldown per user per exam
        String rateLimitKey = "submit:" + (userId != null ? userId : "anon") + ":" + examId;
        if (!rateLimiter.isAllowed(rateLimitKey)) {
            throw new RuntimeException("提交过于频繁，请稍后再试");
        }
        var exam = examRepository.findById(examId)
                .orElseThrow(() -> new RuntimeException("问卷不存在"));

        if (!"published".equals(exam.getStatus())) {
            throw new RuntimeException("问卷未发布");
        }

        if (exam.getDeadline() != null && LocalDateTime.now().isAfter(exam.getDeadline())) {
            exam.setStatus("closed");
            examRepository.save(exam);
            throw new RuntimeException("问卷已截止");
        }

        if (exam.getTenant() != null && !exam.getTenant().getEnabled()) {
            throw new RuntimeException("该问卷所属租户已被禁用");
        }

        if ("PRIVATE".equals(exam.getVisibility())) {
            throw new RuntimeException("此问卷暂未开放提交");
        }
        if ("TENANT".equals(exam.getVisibility())) {
            if (tenantId == null || exam.getTenant() == null || !tenantId.equals(exam.getTenant().getId())) {
                throw new RuntimeException("您没有权限提交此问卷");
            }
        }

        // Null-safe answers check
        if (dto.getAnswers() == null || dto.getAnswers().isEmpty()) {
            throw new RuntimeException("答案不能为空");
        }

        var submission = new Submission();
        submission.setExam(exam);
        submission.setTenantId(exam.getTenant() != null ? exam.getTenant().getId() : null);

        // Check for duplicate questionIds
        var questionIds = dto.getAnswers().stream()
                .map(a -> a.getQuestionId())
                .toList();
        var uniqueIds = new HashSet<>(questionIds);
        if (uniqueIds.size() != questionIds.size()) {
            throw new RuntimeException("存在重复的题目答案");
        }

        var answeredIds = new HashSet<>(questionIds);
        for (var q : exam.getQuestions()) {
            if (Boolean.TRUE.equals(q.getRequired()) && !answeredIds.contains(q.getId())) {
                throw new RuntimeException("存在未作答的必填题");
            }
        }
        for (var answerDTO : dto.getAnswers()) {
            var q = exam.getQuestions().stream()
                    .filter(examQ -> examQ.getId().equals(answerDTO.getQuestionId()))
                    .findFirst()
                    .orElseThrow(() -> new RuntimeException("题目不存在: " + answerDTO.getQuestionId()));
            if (Boolean.TRUE.equals(q.getRequired()) && (answerDTO.getValue() == null || answerDTO.getValue().trim().isEmpty())) {
                throw new RuntimeException("必填题答案不能为空");
            }
        }

        submission = submissionRepository.save(submission);

        for (var answerDTO : dto.getAnswers()) {
            var question = exam.getQuestions().stream()
                    .filter(q -> q.getId().equals(answerDTO.getQuestionId()))
                    .findFirst()
                    .orElseThrow(() -> new RuntimeException("题目不存在: " + answerDTO.getQuestionId()));

            var answer = new Answer();
            answer.setSubmission(submission);
            answer.setQuestion(question);
            answer.setValue(answerDTO.getValue());
            answerRepository.save(answer);
        }

        // Generate message for exam creator
        if (exam.getCreator() != null) {
            messageService.createMessage(
                    exam.getCreator(),
                    exam.getTenant(),
                    "info",
                    "收到新提交",
                    "问卷「" + exam.getTitle() + "」收到一份新的提交",
                    "submission",
                    submission.getId()
            );
        }

        return submission;
    }

    public ExamStatsDTO getStats(Long examId) {
        var exam = examRepository.findById(examId)
                .orElseThrow(() -> new RuntimeException("问卷不存在"));

        var stats = new ExamStatsDTO();
        stats.setSubmissionCount(submissionRepository.countByExamId(examId));

        var answers = answerRepository.findBySubmissionExamId(examId);
        var questionAnswers = answers.stream()
                .filter(a -> a.getQuestion() != null)
                .collect(Collectors.groupingBy(a -> a.getQuestion().getId()));

        Map<Long, ExamStatsDTO.QuestionStats> questionStatsMap = new HashMap<>();

        for (var q : exam.getQuestions()) {
            var qStats = new ExamStatsDTO.QuestionStats();
            var qAnswers = questionAnswers.getOrDefault(q.getId(), List.of());
            qStats.setAnswerCount(qAnswers.size());

            Map<String, Long> distribution = new HashMap<>();
            for (var a : qAnswers) {
                if (a.getValue() != null) {
                    distribution.merge(a.getValue(), 1L, Long::sum);
                }
            }
            qStats.setDistribution(distribution);
            questionStatsMap.put(q.getId(), qStats);
        }

        stats.setQuestionStats(questionStatsMap);
        return stats;
    }

    public Page<Submission> listSubmissions(Long examId, int page, int size) {
        return submissionRepository.findByExamIdOrderBySubmittedAtDesc(examId, PageRequest.of(page, size));
    }

    public Submission getSubmissionDetail(Long submissionId) {
        return submissionRepository.findById(submissionId)
                .orElseThrow(() -> new RuntimeException("提交记录不存在"));
    }

    public List<Map<String, Object>> getOverviewStats(Long userId, String role, Long tenantId) {
        List<com.exameditor.model.Exam> exams;
        if ("SUPER_ADMIN".equals(role)) {
            exams = examRepository.findAll();
        } else if ("TENANT_ADMIN".equals(role) && tenantId != null) {
            exams = examRepository.findByTenantIdOrderByCreatedAtDesc(tenantId);
        } else {
            exams = examRepository.findByCreatorIdOrderByCreatedAtDesc(userId);
        }

        // Batch count to avoid N+1
        Map<Long, Long> countMap = new HashMap<>();
        for (var exam : exams) {
            countMap.put(exam.getId(), submissionRepository.countByExamId(exam.getId()));
        }

        return exams.stream().map(exam -> {
            Map<String, Object> m = new HashMap<>();
            m.put("examId", exam.getId());
            m.put("title", exam.getTitle());
            m.put("type", exam.getType());
            m.put("status", exam.getStatus());
            m.put("submissionCount", countMap.getOrDefault(exam.getId(), 0L));
            return m;
        }).toList();
    }
}
