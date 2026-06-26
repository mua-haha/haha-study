package com.exameditor.controller;

import com.exameditor.dto.QuestionDTO;
import com.exameditor.model.User;
import com.exameditor.repository.UserRepository;
import com.exameditor.service.QuestionBankService;
import com.exameditor.service.PermissionService;
import com.exameditor.config.JwtUtil;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import org.springframework.data.domain.Page;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Map;

@RestController
@RequestMapping("/api/questions")
public class QuestionBankController {

    private static final Logger log = LoggerFactory.getLogger(QuestionBankController.class);
    private static final int MAX_PAGE_SIZE = 100;
    private static final int MAX_CSV_ROWS = 500;

    private final QuestionBankService questionBankService;
    private final PermissionService permissionService;
    private final UserRepository userRepository;
    private final JwtUtil jwtUtil;

    public QuestionBankController(QuestionBankService questionBankService,
                                  PermissionService permissionService,
                                  UserRepository userRepository,
                                  JwtUtil jwtUtil) {
        this.questionBankService = questionBankService;
        this.permissionService = permissionService;
        this.userRepository = userRepository;
        this.jwtUtil = jwtUtil;
    }

    @GetMapping
    public ResponseEntity<?> list(
            @RequestHeader("Authorization") String authHeader,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category) {
        size = Math.min(size, MAX_PAGE_SIZE);
        var user = resolveUserEntity(authHeader);
        if (!permissionService.hasPermission(user.getRole(), "question:list")) {
            return ResponseEntity.status(403).body(Map.of("error", "无权限访问"));
        }
        Long tenantId = user.getTenant() != null ? user.getTenant().getId() : null;
        var result = questionBankService.list(user.getRole(), user.getId(), tenantId, page, size, search, category);
        var dtos = result.getContent().stream().map(QuestionBankService::toDTO).toList();
        return ResponseEntity.ok(Map.of(
            "content", dtos,
            "totalElements", result.getTotalElements(),
            "totalPages", result.getTotalPages(),
            "page", result.getNumber()
        ));
    }

    @GetMapping("/categories")
    public ResponseEntity<?> listCategories(@RequestHeader("Authorization") String authHeader) {
        var user = resolveUserEntity(authHeader);
        if (!permissionService.hasPermission(user.getRole(), "question:list")) {
            return ResponseEntity.status(403).body(Map.of("error", "无权限访问"));
        }
        Long tenantId = user.getTenant() != null ? user.getTenant().getId() : null;
        var categories = questionBankService.listCategories(user.getRole(), user.getId(), tenantId);
        return ResponseEntity.ok(categories);
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getById(@PathVariable Long id,
                                     @RequestHeader("Authorization") String authHeader) {
        var user = resolveUserEntity(authHeader);
        if (!permissionService.hasPermission(user.getRole(), "question:list")) {
            return ResponseEntity.status(403).body(Map.of("error", "无权限访问"));
        }
        var q = questionBankService.findById(id);
        Long tenantId = user.getTenant() != null ? user.getTenant().getId() : null;
        if (!questionBankService.canAccess(q, user.getRole(), user.getId(), tenantId)) {
            return ResponseEntity.status(403).body(Map.of("error", "无权限访问"));
        }
        return ResponseEntity.ok(QuestionBankService.toDTO(q));
    }

    @PostMapping
    public ResponseEntity<?> create(@Valid @RequestBody QuestionDTO dto,
                                    @RequestHeader("Authorization") String authHeader) {
        var user = resolveUserEntity(authHeader);
        if (!permissionService.hasPermission(user.getRole(), "question:create")) {
            return ResponseEntity.status(403).body(Map.of("error", "无权限访问"));
        }
        var q = questionBankService.create(dto, user);
        return ResponseEntity.ok(QuestionBankService.toDTO(q));
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Long id,
                                    @Valid @RequestBody QuestionDTO dto,
                                    @RequestHeader("Authorization") String authHeader) {
        var user = resolveUserEntity(authHeader);
        if (!permissionService.hasPermission(user.getRole(), "question:update")) {
            return ResponseEntity.status(403).body(Map.of("error", "无权限访问"));
        }
        var q = questionBankService.findById(id);
        Long tenantId = user.getTenant() != null ? user.getTenant().getId() : null;
        if (!questionBankService.canAccess(q, user.getRole(), user.getId(), tenantId)) {
            return ResponseEntity.status(403).body(Map.of("error", "无权限访问"));
        }
        return ResponseEntity.ok(QuestionBankService.toDTO(questionBankService.update(id, dto)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id,
                                    @RequestHeader("Authorization") String authHeader) {
        var user = resolveUserEntity(authHeader);
        if (!permissionService.hasPermission(user.getRole(), "question:delete")) {
            return ResponseEntity.status(403).body(Map.of("error", "无权限访问"));
        }
        var q = questionBankService.findById(id);
        Long tenantId = user.getTenant() != null ? user.getTenant().getId() : null;
        if (!questionBankService.canAccess(q, user.getRole(), user.getId(), tenantId)) {
            return ResponseEntity.status(403).body(Map.of("error", "无权限访问"));
        }
        questionBankService.delete(id);
        return ResponseEntity.ok(Map.of("message", "已删除"));
    }

    @PostMapping("/import")
    public ResponseEntity<?> importCSV(@RequestParam("file") MultipartFile file,
                                       @RequestHeader("Authorization") String authHeader) {
        var user = resolveUserEntity(authHeader);
        if (!permissionService.hasPermission(user.getRole(), "question:create")) {
            return ResponseEntity.status(403).body(Map.of("error", "无权限访问"));
        }
        if (file.getSize() > 5 * 1024 * 1024) {
            return ResponseEntity.badRequest().body(Map.of("error", "文件大小超过限制（最大5MB）"));
        }
        try (var reader = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            var lines = reader.lines().toList();
            if (lines.size() < 2) {
                return ResponseEntity.badRequest().body(Map.of("error", "CSV至少需要标题行和一行数据"));
            }
            if (lines.size() > MAX_CSV_ROWS + 1) {
                return ResponseEntity.badRequest().body(Map.of("error", "CSV最多支持500行数据"));
            }
            var created = new ArrayList<>();
            for (int i = 1; i < lines.size(); i++) {
                var line = lines.get(i).trim();
                if (line.isEmpty()) continue;
                var parts = parseCsvLine(line);
                if (parts.length < 2) continue;
                var dto = new QuestionDTO();
                dto.setType(parts[0].trim());
                dto.setTitle(parts[1].trim());
                dto.setRequired(parts.length > 2 && "是".equals(parts[2].trim()));
                if (parts.length > 3 && !parts[3].trim().isEmpty()) {
                    try {
                        dto.setScore(Integer.parseInt(parts[3].trim()));
                    } catch (NumberFormatException e) {
                        dto.setScore(0);
                    }
                } else {
                    dto.setScore(0);
                }
                dto.setCategory(parts.length > 4 ? parts[4].trim() : null);
                if ("single".equals(dto.getType()) || "multi".equals(dto.getType())) {
                    var options = new ArrayList<com.exameditor.dto.OptionDTO>();
                    for (int j = 5; j < parts.length; j++) {
                        var text = parts[j].trim();
                        if (!text.isEmpty()) {
                            var opt = new com.exameditor.dto.OptionDTO();
                            int idx = options.size();
                            if (idx < 26) {
                                opt.setLabel(String.valueOf((char)('A' + idx)));
                            } else {
                                opt.setLabel(String.valueOf((char)('A' + idx / 26 - 1)) + (char)('A' + idx % 26));
                            }
                            opt.setText(text);
                            options.add(opt);
                        }
                    }
                    dto.setOptions(options);
                }
                var q = questionBankService.create(dto, user);
                created.add(QuestionBankService.toDTO(q));
            }
            log.info("CSV导入成功: {} 道题目, 操作者: {}", created.size(), user.getUsername());
            return ResponseEntity.ok(Map.of("message", "成功导入 " + created.size() + " 道题目", "count", created.size()));
        } catch (Exception e) {
            log.error("CSV导入失败", e);
            return ResponseEntity.badRequest().body(Map.of("error", "导入失败: " + e.getMessage()));
        }
    }

    private String[] parseCsvLine(String line) {
        var result = new ArrayList<String>();
        var current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(c);
                }
            } else {
                if (c == '"') {
                    inQuotes = true;
                } else if (c == ',') {
                    result.add(current.toString());
                    current = new StringBuilder();
                } else {
                    current.append(c);
                }
            }
        }
        result.add(current.toString());
        return result.toArray(new String[0]);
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
