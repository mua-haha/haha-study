package com.exameditor.controller;

import com.exameditor.config.JwtUtil;
import com.exameditor.service.OperationLogService;
import io.jsonwebtoken.Claims;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/sys")
public class OperationLogController {

    private static final Logger log = LoggerFactory.getLogger(OperationLogController.class);
    private static final int MAX_PAGE_SIZE = 100;

    private final OperationLogService logService;
    private final JwtUtil jwtUtil;

    public OperationLogController(OperationLogService logService, JwtUtil jwtUtil) {
        this.logService = logService;
        this.jwtUtil = jwtUtil;
    }

    @GetMapping("/operations")
    public ResponseEntity<?> listOperations(
            @RequestHeader("Authorization") String authHeader,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String username) {
        try {
            String token = authHeader.replace("Bearer ", "");
            Claims claims = jwtUtil.parseToken(token);
            String role = claims.get("role", String.class);
            Long userId = claims.get("userId", Long.class);
            Long tenantId = claims.get("tenantId", Long.class);

            size = Math.min(size, MAX_PAGE_SIZE);
            var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
            var result = logService.listFiltered(pageable, role, userId, tenantId, action, username);
            return ResponseEntity.ok(Map.of(
                    "content", result.getContent(),
                    "totalElements", result.getTotalElements(),
                    "totalPages", result.getTotalPages(),
                    "page", result.getNumber()
            ));
        } catch (Exception e) {
            log.warn("操作日志查询失败: {}", e.getMessage());
            return ResponseEntity.status(401).body(Map.of("error", "登录已过期，请重新登录"));
        }
    }
}
