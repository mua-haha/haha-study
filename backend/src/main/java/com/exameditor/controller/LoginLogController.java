package com.exameditor.controller;

import com.exameditor.config.JwtUtil;
import com.exameditor.repository.LoginLogRepository;
import com.exameditor.repository.UserRepository;
import com.exameditor.service.PermissionService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class LoginLogController {

    private final LoginLogRepository loginLogRepository;
    private final UserRepository userRepository;
    private final PermissionService permissionService;
    private final JwtUtil jwtUtil;

    public LoginLogController(LoginLogRepository loginLogRepository,
                              UserRepository userRepository,
                              PermissionService permissionService,
                              JwtUtil jwtUtil) {
        this.loginLogRepository = loginLogRepository;
        this.userRepository = userRepository;
        this.permissionService = permissionService;
        this.jwtUtil = jwtUtil;
    }

    @GetMapping("/login-logs")
    public ResponseEntity<?> getLoginLogs(@RequestHeader("Authorization") String authHeader,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "20") int size,
                                           @RequestParam(required = false) String username) {
        try {
            String token = authHeader.replace("Bearer ", "");
            var claims = jwtUtil.parseToken(token);
            Long userId = claims.get("userId", Long.class);
            String role = claims.get("role", String.class);
            Long tenantId = claims.get("tenantId", Long.class);

            size = Math.min(size, 100);
            var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));

            if ("SUPER_ADMIN".equals(role)) {
                var logs = loginLogRepository.searchAll(username, pageable);
                return ResponseEntity.ok(Map.of(
                        "content", logs.getContent(),
                        "totalElements", logs.getTotalElements(),
                        "totalPages", logs.getTotalPages(),
                        "page", logs.getNumber()
                ));
            }

            if ("TENANT_ADMIN".equals(role) && tenantId != null) {
                var logs = loginLogRepository.searchByTenant(tenantId, username, pageable);
                return ResponseEntity.ok(Map.of(
                        "content", logs.getContent(),
                        "totalElements", logs.getTotalElements(),
                        "totalPages", logs.getTotalPages(),
                        "page", logs.getNumber()
                ));
            }

            // Regular user: only own logs
            var logs = loginLogRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable);
            long total = loginLogRepository.countByUserId(userId);
            return ResponseEntity.ok(Map.of(
                    "content", logs,
                    "totalElements", total,
                    "totalPages", (total + size - 1) / size,
                    "page", page
            ));
        } catch (Exception e) {
            return ResponseEntity.status(401).body(Map.of("error", "登录已过期，请重新登录"));
        }
    }
}
