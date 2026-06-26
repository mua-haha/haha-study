package com.exameditor.controller;

import com.exameditor.dto.SubmitDTO;
import com.exameditor.model.Answer;
import com.exameditor.model.Submission;
import com.exameditor.service.ExamService;
import com.exameditor.service.SubmissionService;
import com.exameditor.config.JwtUtil;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
public class SubmissionController {

    private static final Logger log = LoggerFactory.getLogger(SubmissionController.class);
    private static final int MAX_PAGE_SIZE = 100;

    private final SubmissionService submissionService;
    private final ExamService examService;
    private final JwtUtil jwtUtil;

    public SubmissionController(SubmissionService submissionService, ExamService examService, JwtUtil jwtUtil) {
        this.submissionService = submissionService;
        this.examService = examService;
        this.jwtUtil = jwtUtil;
    }

    @PostMapping("/exams/{examId}/submit")
    public ResponseEntity<?> submit(@PathVariable Long examId,
                                    @Valid @RequestBody SubmitDTO dto,
                                    @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            Long userId = -1L;
            String role = "ANONYMOUS";
            Long tenantId = null;

            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                try {
                    var claims = jwtUtil.parseToken(authHeader.replace("Bearer ", ""));
                    userId = claims.get("userId", Long.class);
                    role = claims.get("role", String.class);
                    tenantId = claims.get("tenantId", Long.class);
                } catch (Exception ignored) {}
            }

            dto.setExamId(examId);
            var submission = submissionService.submit(examId, dto, userId, role, tenantId);
            log.info("问卷提交: examId={}, submissionId={}, userId={}", examId, submission.getId(), userId);
            return ResponseEntity.ok(Map.of(
                    "submissionId", submission.getId(),
                    "message", "提交成功"
            ));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/exams/{examId}/stats")
    public ResponseEntity<?> stats(@PathVariable Long examId,
                                   @RequestHeader(value = "Authorization", required = false) String authHeader) {
        var userInfo = resolveUser(authHeader);
        var exam = examService.findById(examId);
        Long userId = userInfo != null ? (Long) userInfo[0] : -1L;
        String role = userInfo != null ? (String) userInfo[1] : "ANONYMOUS";
        Long tenantId = userInfo != null ? (Long) userInfo[2] : null;
        if (!examService.canView(exam, userId, role, tenantId)) {
            return ResponseEntity.status(403).body(Map.of("error", "无权限访问"));
        }
        var stats = submissionService.getStats(examId);
        return ResponseEntity.ok(stats);
    }

    @GetMapping("/exams/stats/overview")
    public ResponseEntity<?> overview(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        var userInfo = resolveUser(authHeader);
        Long userId = userInfo != null ? (Long) userInfo[0] : -1L;
        String role = userInfo != null ? (String) userInfo[1] : "ANONYMOUS";
        Long tenantId = userInfo != null ? (Long) userInfo[2] : null;
        var stats = submissionService.getOverviewStats(userId, role, tenantId);
        return ResponseEntity.ok(stats);
    }

    @GetMapping("/exams/{examId}/submissions")
    public ResponseEntity<?> listSubmissions(@PathVariable Long examId,
                                              @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "20") int size,
                                              @RequestHeader(value = "Authorization", required = false) String authHeader) {
        size = Math.min(size, MAX_PAGE_SIZE);
        var userInfo = resolveUser(authHeader);
        var exam = examService.findById(examId);
        Long userId = userInfo != null ? (Long) userInfo[0] : -1L;
        String role = userInfo != null ? (String) userInfo[1] : "ANONYMOUS";
        Long tenantId = userInfo != null ? (Long) userInfo[2] : null;
        if (!examService.canAccess(exam, userId, role, tenantId)) {
            return ResponseEntity.status(403).body(Map.of("error", "无权限访问"));
        }
        var subs = submissionService.listSubmissions(examId, page, size);
        var dtos = subs.map(s -> Map.of(
                "id", s.getId(),
                "submittedAt", s.getSubmittedAt().toString()
        ));
        return ResponseEntity.ok(Map.of(
                "content", dtos.getContent(),
                "totalElements", dtos.getTotalElements(),
                "page", dtos.getNumber()
        ));
    }

    @GetMapping("/submissions/{id}")
    public ResponseEntity<?> getSubmission(@PathVariable Long id,
                                           @RequestHeader(value = "Authorization", required = false) String authHeader) {
        var sub = submissionService.getSubmissionDetail(id);
        var userInfo = resolveUser(authHeader);
        Long userId = userInfo != null ? (Long) userInfo[0] : -1L;
        String role = userInfo != null ? (String) userInfo[1] : "ANONYMOUS";
        Long tenantId = userInfo != null ? (Long) userInfo[2] : null;
        if (!examService.canAccess(sub.getExam(), userId, role, tenantId)) {
            return ResponseEntity.status(403).body(Map.of("error", "无权限访问"));
        }
        var answers = sub.getExam().getQuestions().stream().map(q -> {
            var answer = sub.getAnswers() != null ? sub.getAnswers().stream()
                    .filter(a -> a.getQuestion() != null && a.getQuestion().getId().equals(q.getId()))
                    .findFirst().orElse(null) : null;
            return Map.of(
                    "questionId", q.getId(),
                    "questionTitle", q.getTitle(),
                    "questionType", q.getType(),
                    "value", answer != null ? answer.getValue() : ""
            );
        }).toList();
        return ResponseEntity.ok(Map.of(
                "id", sub.getId(),
                "examId", sub.getExam().getId(),
                "examTitle", sub.getExam().getTitle(),
                "submittedAt", sub.getSubmittedAt().toString(),
                "answers", answers
        ));
    }

    private Object[] resolveUser(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) return null;
        try {
            var claims = jwtUtil.parseToken(authHeader.replace("Bearer ", ""));
            return new Object[]{
                    claims.get("userId", Long.class),
                    claims.get("role", String.class),
                    claims.get("tenantId", Long.class)
            };
        } catch (Exception e) {
            return null;
        }
    }
}
