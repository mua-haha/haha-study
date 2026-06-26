package com.exameditor.controller;

import com.exameditor.dto.ExamDTO;
import com.exameditor.model.Exam;
import com.exameditor.model.User;
import com.exameditor.repository.UserRepository;
import com.exameditor.service.ExamService;
import com.exameditor.service.OperationLogService;
import com.exameditor.config.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/exams")
public class ExamController {

    private static final Logger log = LoggerFactory.getLogger(ExamController.class);
    private static final Set<String> VALID_STATUSES = Set.of("draft", "published", "closed");
    private static final Set<String> VALID_VISIBILITIES = Set.of("PUBLIC", "TENANT", "PRIVATE");
    private static final Set<String> VALID_TYPES = Set.of("survey", "exam", "vote", "assessment", "registration");
    private static final int MAX_PAGE_SIZE = 100;

    private final ExamService examService;
    private final UserRepository userRepository;
    private final JwtUtil jwtUtil;
    private final OperationLogService operationLogService;

    public ExamController(ExamService examService,
                          UserRepository userRepository,
                          JwtUtil jwtUtil,
                          OperationLogService operationLogService) {
        this.examService = examService;
        this.userRepository = userRepository;
        this.jwtUtil = jwtUtil;
        this.operationLogService = operationLogService;
    }

    @GetMapping
    public ResponseEntity<?> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String type,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {

        size = Math.min(size, MAX_PAGE_SIZE);
        var userInfo = resolveUser(authHeader);
        Long userId = userInfo != null ? (Long) userInfo[0] : -1L;
        String role = userInfo != null ? (String) userInfo[1] : "ANONYMOUS";
        Long tenantId = userInfo != null ? (Long) userInfo[2] : null;

        Page<Exam> exams = examService.list(userId, role, tenantId, status, page, size);

        // Type filter (client-side after pagination for now)
        var examList = exams.getContent();
        if (type != null && !type.isEmpty()) {
            examList = examList.stream().filter(e -> type.equals(e.getType())).toList();
        }

        // Batch count submissionCount
        var examIds = examList.stream().map(Exam::getId).toList();
        var countMap = examService.batchSubmissionCount(examIds);

        var dtos = examList.stream().map(e -> {
            var dto = ExamService.toDTO(e);
            dto.setSubmissionCount(countMap.getOrDefault(e.getId(), 0L));
            return dto;
        }).toList();

        return ResponseEntity.ok(Map.of(
                "content", dtos,
                "totalPages", exams.getTotalPages(),
                "totalElements", exams.getTotalElements(),
                "page", exams.getNumber(),
                "size", exams.getSize()
        ));
    }

    @PostMapping
    public ResponseEntity<?> create(@Valid @RequestBody ExamDTO dto,
                                    @RequestHeader("Authorization") String authHeader,
                                    HttpServletRequest request) {
        if (dto.getType() != null && !dto.getType().isBlank() && !VALID_TYPES.contains(dto.getType())) {
            return ResponseEntity.badRequest().body(Map.of("error", "无效的问卷类型"));
        }
        if (dto.getVisibility() != null && !dto.getVisibility().isBlank() && !VALID_VISIBILITIES.contains(dto.getVisibility())) {
            return ResponseEntity.badRequest().body(Map.of("error", "无效的可见性设置"));
        }
        var user = resolveUserEntity(authHeader);
        var exam = examService.create(dto, user);
        operationLogService.log(user.getId(), user.getUsername(), "exam:create", "exam", exam.getId(),
                "创建问卷「" + exam.getTitle() + "」", request,
                user.getTenant() != null ? user.getTenant().getId() : null);
        return ResponseEntity.ok(ExamService.toDTO(exam));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getById(@PathVariable Long id,
                                     @RequestHeader(value = "Authorization", required = false) String authHeader) {
        var exam = examService.findById(id);
        var userInfo = resolveUser(authHeader);
        Long userId = userInfo != null ? (Long) userInfo[0] : -1L;
        String role = userInfo != null ? (String) userInfo[1] : "ANONYMOUS";
        Long tenantId = userInfo != null ? (Long) userInfo[2] : null;

        if (!examService.canView(exam, userId, role, tenantId)) {
            return ResponseEntity.status(403).body(Map.of("error", "无权限访问"));
        }

        return ResponseEntity.ok(ExamService.toDTO(exam));
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Long id,
                                    @Valid @RequestBody ExamDTO dto,
                                    @RequestHeader("Authorization") String authHeader) {
        var exam = examService.findById(id);
        var user = resolveUserEntity(authHeader);
        Long tenantId = user.getTenant() != null ? user.getTenant().getId() : null;
        if (!examService.canAccess(exam, user.getId(), user.getRole(), tenantId)) {
            return ResponseEntity.status(403).body(Map.of("error", "无权限访问"));
        }
        if ("published".equals(exam.getStatus())) {
            return ResponseEntity.badRequest().body(Map.of("error", "已发布的问卷不能直接修改，请先下架"));
        }
        if (dto.getVisibility() != null && !dto.getVisibility().isBlank() && !VALID_VISIBILITIES.contains(dto.getVisibility())) {
            return ResponseEntity.badRequest().body(Map.of("error", "无效的可见性设置"));
        }
        return ResponseEntity.ok(ExamService.toDTO(examService.update(id, dto)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id,
                                    @RequestHeader("Authorization") String authHeader,
                                    HttpServletRequest request) {
        var exam = examService.findById(id);
        var user = resolveUserEntity(authHeader);
        Long tenantId = user.getTenant() != null ? user.getTenant().getId() : null;
        if (!examService.canAccess(exam, user.getId(), user.getRole(), tenantId)) {
            return ResponseEntity.status(403).body(Map.of("error", "无权限访问"));
        }
        examService.delete(id);
        operationLogService.log(user.getId(), user.getUsername(), "exam:delete", "exam", id,
                "删除问卷「" + exam.getTitle() + "」", request, tenantId);
        return ResponseEntity.ok(Map.of("message", "已删除"));
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<?> updateStatus(@PathVariable Long id,
                                          @RequestBody Map<String, String> body,
                                          @RequestHeader("Authorization") String authHeader,
                                          HttpServletRequest request) {
        var status = body.get("status");
        if (status == null || !VALID_STATUSES.contains(status)) {
            return ResponseEntity.badRequest().body(Map.of("error", "无效的状态值，允许: draft, published, closed"));
        }
        var exam = examService.findById(id);
        var user = resolveUserEntity(authHeader);
        Long tenantId = user.getTenant() != null ? user.getTenant().getId() : null;
        if (!examService.canAccess(exam, user.getId(), user.getRole(), tenantId)) {
            return ResponseEntity.status(403).body(Map.of("error", "无权限访问"));
        }
        var updated = examService.updateStatus(id, status);
        operationLogService.log(user.getId(), user.getUsername(), "exam:update_status", "exam", id,
                "问卷「" + exam.getTitle() + "」状态变更为 " + status, request, tenantId);
        return ResponseEntity.ok(ExamService.toDTO(updated));
    }

    @PostMapping("/{id}/copy")
    public ResponseEntity<?> copy(@PathVariable Long id,
                                  @RequestHeader("Authorization") String authHeader,
                                  HttpServletRequest request) {
        var user = resolveUserEntity(authHeader);
        var exam = examService.findById(id);
        Long tenantId = user.getTenant() != null ? user.getTenant().getId() : null;
        if (!examService.canView(exam, user.getId(), user.getRole(), tenantId)) {
            return ResponseEntity.status(403).body(Map.of("error", "无权限访问"));
        }
        if (!examService.canCopy(exam, user.getId(), user.getRole(), tenantId)) {
            return ResponseEntity.status(403).body(Map.of("error", "无权限复制该问卷"));
        }
        var copy = examService.copy(id, user);
        operationLogService.log(user.getId(), user.getUsername(), "exam:copy", "exam", id,
                "复制问卷「" + exam.getTitle() + "」", request, tenantId);
        return ResponseEntity.ok(ExamService.toDTO(copy));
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

    private User resolveUserEntity(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new RuntimeException("未登录");
        }
        try {
            var claims = jwtUtil.parseToken(authHeader.replace("Bearer ", ""));
            Long userId = claims.get("userId", Long.class);
            return userRepository.findById(userId)
                    .orElseThrow(() -> new RuntimeException("用户不存在"));
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("登录已过期，请重新登录");
        }
    }
}
