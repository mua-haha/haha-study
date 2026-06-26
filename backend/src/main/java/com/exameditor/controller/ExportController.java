package com.exameditor.controller;

import com.exameditor.service.ExamService;
import com.exameditor.service.SubmissionService;
import com.exameditor.config.JwtUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/exams")
public class ExportController {

    private static final Logger log = LoggerFactory.getLogger(ExportController.class);

    private final ExamService examService;
    private final SubmissionService submissionService;
    private final JwtUtil jwtUtil;

    public ExportController(ExamService examService, SubmissionService submissionService, JwtUtil jwtUtil) {
        this.examService = examService;
        this.submissionService = submissionService;
        this.jwtUtil = jwtUtil;
    }

    @GetMapping("/{examId}/export/csv")
    public ResponseEntity<?> exportCsv(@PathVariable Long examId,
                                        @RequestHeader("Authorization") String authHeader) {
        var userInfo = resolveUser(authHeader);
        if (userInfo == null) {
            return ResponseEntity.status(401).body(Map.of("error", "未授权"));
        }
        Long userId = (Long) userInfo[0];
        String role = (String) userInfo[1];
        Long tenantId = (Long) userInfo[2];

        var exam = examService.findById(examId);
        if (!examService.canView(exam, userId, role, tenantId)) {
            return ResponseEntity.status(403).body(Map.of("error", "无权限访问"));
        }

        var questions = exam.getQuestions();

        // Stream submissions in batches to avoid OOM
        int batchSize = 500;
        int page = 0;
        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF');
        sb.append("提交编号,提交时间");
        for (var q : questions) {
            sb.append(',');
            sb.append(escapeCsv(q.getTitle()));
        }
        sb.append('\n');

        while (true) {
            var submissions = submissionService.listSubmissions(examId, page, batchSize);
            if (submissions.isEmpty()) break;

            for (var sub : submissions) {
                sb.append(sub.getId()).append(',');
                sb.append(sub.getSubmittedAt().toString()).append(',');

                var answerMap = sub.getAnswers() != null
                        ? sub.getAnswers().stream().collect(Collectors.toMap(
                                a -> a.getQuestion().getId(), a -> a.getValue(), (a, b) -> a))
                        : Map.<Long, String>of();

                for (int i = 0; i < questions.size(); i++) {
                    if (i > 0) sb.append(',');
                    var q = questions.get(i);
                    var val = answerMap.getOrDefault(q.getId(), "");
                    sb.append(escapeCsv(val));
                }
                sb.append('\n');
            }

            if (submissions.getContent().size() < batchSize) break;
            page++;
        }

        var headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("text/csv; charset=UTF-8"));
        headers.set(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"exam-" + examId + "-submissions.csv\"");

        log.info("CSV导出: examId={}, 操作者: userId={}", examId, userId);
        return ResponseEntity.ok().headers(headers).body(sb.toString());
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

    private String escapeCsv(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
