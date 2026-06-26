package com.exameditor.controller;

import com.exameditor.dto.AuthResponse;
import com.exameditor.dto.RegisterDTO;
import com.exameditor.model.User;
import com.exameditor.repository.UserRepository;
import com.exameditor.service.PermissionService;
import com.exameditor.service.OperationLogService;
import com.exameditor.config.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import com.exameditor.model.Tenant;
import com.exameditor.repository.TenantRepository;
import java.security.SecureRandom;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api")
public class UserAdminController {

    private static final Logger log = LoggerFactory.getLogger(UserAdminController.class);
    private static final Set<String> VALID_ROLES = Set.of("SUPER_ADMIN", "TENANT_ADMIN", "USER");

    private final UserRepository userRepository;
    private final TenantRepository tenantRepository;
    private final PermissionService permissionService;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final OperationLogService operationLogService;

    public UserAdminController(UserRepository userRepository,
                                TenantRepository tenantRepository,
                                PermissionService permissionService,
                                PasswordEncoder passwordEncoder,
                                JwtUtil jwtUtil,
                                OperationLogService operationLogService) {
        this.userRepository = userRepository;
        this.tenantRepository = tenantRepository;
        this.permissionService = permissionService;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.operationLogService = operationLogService;
    }

    @GetMapping("/users")
    public ResponseEntity<?> listUsers(@RequestHeader("Authorization") String authHeader) {
        var admin = resolveUser(authHeader);
        if (!permissionService.hasPermission(admin.getRole(), "user:list")) {
            return ResponseEntity.status(403).body(Map.of("error", "无权限访问"));
        }
        if ("SUPER_ADMIN".equals(admin.getRole())) {
            return ResponseEntity.ok(userRepository.findAll());
        }
        var tenantId = admin.getTenant() != null ? admin.getTenant().getId() : null;
        if (tenantId != null) {
            return ResponseEntity.ok(userRepository.findByTenantIdOrderByCreatedAtDesc(tenantId));
        }
        return ResponseEntity.ok(List.of());
    }

    @PostMapping("/users")
    public ResponseEntity<?> createUser(@Valid @RequestBody RegisterDTO dto,
                                        @RequestHeader("Authorization") String authHeader,
                                        HttpServletRequest request) {
        var admin = resolveUser(authHeader);
        if (!permissionService.hasPermission(admin.getRole(), "user:create")) {
            return ResponseEntity.status(403).body(Map.of("error", "无权限访问"));
        }

        if (userRepository.existsByUsername(dto.getUsername())) {
            return ResponseEntity.badRequest().body(Map.of("error", "用户名已存在"));
        }

        var role = dto.getRole() != null ? dto.getRole() : "USER";
        if (!VALID_ROLES.contains(role)) {
            return ResponseEntity.badRequest().body(Map.of("error", "无效的角色"));
        }

        if ("TENANT_ADMIN".equals(role) && !"SUPER_ADMIN".equals(admin.getRole())) {
            return ResponseEntity.status(403).body(Map.of("error", "仅超级管理员可以创建租户管理员"));
        }
        if ("SUPER_ADMIN".equals(role) && !"SUPER_ADMIN".equals(admin.getRole())) {
            return ResponseEntity.status(403).body(Map.of("error", "仅超级管理员可以创建超级管理员"));
        }

        var tenant = admin.getTenant();
        if ("SUPER_ADMIN".equals(admin.getRole()) && dto.getTenantId() != null) {
            tenant = tenantRepository.findById(dto.getTenantId()).orElse(null);
        }

        var user = new User(tenant, dto.getUsername(),
                passwordEncoder.encode(dto.getPassword()),
                dto.getNickname() != null ? dto.getNickname() : dto.getUsername(),
                role);
        user = userRepository.save(user);
        log.info("用户创建成功: {} (角色: {})", user.getUsername(), role);
        operationLogService.log(admin.getId(), admin.getUsername(), "user:create", "user", user.getId(),
                "创建用户 " + user.getUsername() + "，角色: " + role, request,
                admin.getTenant() != null ? admin.getTenant().getId() : null);

        Long tenantId = user.getTenant() != null ? user.getTenant().getId() : null;
        String tenantName = user.getTenant() != null ? user.getTenant().getName() : null;
        var token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole(), tenantId);
        return ResponseEntity.ok(new AuthResponse(token, user.getId(), user.getUsername(),
                user.getNickname(), user.getRole(), tenantId, tenantName));
    }

    @PutMapping("/users/{id}")
    public ResponseEntity<?> updateUser(@PathVariable Long id,
                                        @RequestBody Map<String, Object> body,
                                        @RequestHeader("Authorization") String authHeader,
                                        HttpServletRequest request) {
        var admin = resolveUser(authHeader);
        if (!permissionService.hasPermission(admin.getRole(), "user:update_role")) {
            return ResponseEntity.status(403).body(Map.of("error", "无权限访问"));
        }

        var target = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("用户不存在"));

        // Tenant boundary: non-super-admin can only modify users in same tenant
        if (!"SUPER_ADMIN".equals(admin.getRole())) {
            var adminTenantId = admin.getTenant() != null ? admin.getTenant().getId() : null;
            var targetTenantId = target.getTenant() != null ? target.getTenant().getId() : null;
            if (adminTenantId == null || !adminTenantId.equals(targetTenantId)) {
                return ResponseEntity.status(403).body(Map.of("error", "无权操作该用户"));
            }
        }

        if (body.containsKey("nickname")) {
            target.setNickname((String) body.get("nickname"));
        }
        if (body.containsKey("role")) {
            var newRole = (String) body.get("role");
            if (!VALID_ROLES.contains(newRole)) {
                return ResponseEntity.badRequest().body(Map.of("error", "无效的角色"));
            }
            // Role hierarchy: only SUPER_ADMIN can set SUPER_ADMIN or TENANT_ADMIN
            if ("SUPER_ADMIN".equals(newRole) && !"SUPER_ADMIN".equals(admin.getRole())) {
                return ResponseEntity.status(403).body(Map.of("error", "仅超级管理员可以设置超级管理员角色"));
            }
            if ("TENANT_ADMIN".equals(newRole) && !"SUPER_ADMIN".equals(admin.getRole())) {
                return ResponseEntity.status(403).body(Map.of("error", "仅超级管理员可以设置租户管理员角色"));
            }
            target.setRole(newRole);
        }
        if (body.containsKey("tenantId")) {
            var tid = body.get("tenantId");
            if (tid != null) {
                var tenant = tenantRepository.findById(Long.valueOf(tid.toString()))
                        .orElseThrow(() -> new RuntimeException("租户不存在"));
                target.setTenant(tenant);
            } else {
                target.setTenant(null);
            }
        }

        userRepository.save(target);
        log.info("用户更新: id={}, 操作者: {}", id, admin.getUsername());
        operationLogService.log(admin.getId(), admin.getUsername(), "user:update", "user", id,
                "更新用户 " + target.getUsername(), request,
                admin.getTenant() != null ? admin.getTenant().getId() : null);
        return ResponseEntity.ok(Map.of("message", "用户已更新"));
    }

    @GetMapping("/users/search")
    public ResponseEntity<?> searchUsers(
            @RequestHeader("Authorization") String authHeader,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String role) {
        var admin = resolveUser(authHeader);
        if (!permissionService.hasPermission(admin.getRole(), "user:list")) {
            return ResponseEntity.status(403).body(Map.of("error", "无权限访问"));
        }
        size = Math.min(size, 100);
        var pageable = PageRequest.of(page, size);
        if ("SUPER_ADMIN".equals(admin.getRole())) {
            var result = userRepository.searchAll(search, role, pageable);
            return ResponseEntity.ok(Map.of(
                    "content", result.getContent(),
                    "totalElements", result.getTotalElements(),
                    "totalPages", result.getTotalPages(),
                    "page", result.getNumber()
            ));
        }
        var tenantId = admin.getTenant() != null ? admin.getTenant().getId() : null;
        if (tenantId != null) {
            var result = userRepository.searchByTenant(tenantId, search, role, pageable);
            return ResponseEntity.ok(Map.of(
                    "content", result.getContent(),
                    "totalElements", result.getTotalElements(),
                    "totalPages", result.getTotalPages(),
                    "page", result.getNumber()
            ));
        }
        return ResponseEntity.ok(Map.of("content", List.of(), "totalElements", 0, "totalPages", 0, "page", 0));
    }

    @PutMapping("/users/{id}/reset-password")
    public ResponseEntity<?> resetPassword(@PathVariable Long id,
                                            @RequestHeader("Authorization") String authHeader,
                                            HttpServletRequest request) {
        var admin = resolveUser(authHeader);
        if (!permissionService.hasPermission(admin.getRole(), "user:update_role")) {
            return ResponseEntity.status(403).body(Map.of("error", "无权限访问"));
        }
        var target = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("用户不存在"));
        if (!"SUPER_ADMIN".equals(admin.getRole())) {
            var adminTenantId = admin.getTenant() != null ? admin.getTenant().getId() : null;
            var targetTenantId = target.getTenant() != null ? target.getTenant().getId() : null;
            if (adminTenantId == null || !adminTenantId.equals(targetTenantId)) {
                return ResponseEntity.status(403).body(Map.of("error", "无权操作该用户"));
            }
        }
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
        SecureRandom random = new SecureRandom();
        StringBuilder sb = new StringBuilder(8);
        for (int i = 0; i < 8; i++) {
            sb.append(chars.charAt(random.nextInt(chars.length())));
        }
        String newPassword = sb.toString();
        target.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(target);
        log.info("密码重置: userId={}, 操作者: {}", id, admin.getUsername());
        operationLogService.log(admin.getId(), admin.getUsername(), "user:reset_password", "user", id,
                "重置用户 " + target.getUsername() + " 的密码", request,
                admin.getTenant() != null ? admin.getTenant().getId() : null);
        return ResponseEntity.ok(Map.of("password", newPassword));
    }

    @PutMapping("/users/{id}/enabled")
    public ResponseEntity<?> toggleEnabled(@PathVariable Long id,
                                            @RequestBody Map<String, Boolean> body,
                                            @RequestHeader("Authorization") String authHeader,
                                            HttpServletRequest request) {
        var admin = resolveUser(authHeader);
        if (!permissionService.hasPermission(admin.getRole(), "user:update_role")) {
            return ResponseEntity.status(403).body(Map.of("error", "无权限访问"));
        }
        var target = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("用户不存在"));

        // Tenant boundary check
        if (!"SUPER_ADMIN".equals(admin.getRole())) {
            var adminTenantId = admin.getTenant() != null ? admin.getTenant().getId() : null;
            var targetTenantId = target.getTenant() != null ? target.getTenant().getId() : null;
            if (adminTenantId == null || !adminTenantId.equals(targetTenantId)) {
                return ResponseEntity.status(403).body(Map.of("error", "无权操作该用户"));
            }
        }

        if (admin.getId().equals(id)) {
            return ResponseEntity.badRequest().body(Map.of("error", "不能禁用自己"));
        }
        Boolean enabled = body.get("enabled");
        if (enabled == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "参数缺失"));
        }
        target.setEnabled(enabled);
        userRepository.save(target);
        log.info("用户状态变更: userId={}, enabled={}, 操作者: {}", id, enabled, admin.getUsername());
        operationLogService.log(admin.getId(), admin.getUsername(), "user:toggle_enabled", "user", id,
                (enabled ? "启用" : "禁用") + "用户 " + target.getUsername(), request,
                admin.getTenant() != null ? admin.getTenant().getId() : null);
        return ResponseEntity.ok(Map.of("message", "用户状态已更新", "enabled", enabled));
    }

    @PutMapping("/users/{id}/role")
    public ResponseEntity<?> updateRole(@PathVariable Long id,
                                        @RequestBody Map<String, String> body,
                                        @RequestHeader("Authorization") String authHeader,
                                        HttpServletRequest request) {
        var admin = resolveUser(authHeader);
        if (!permissionService.hasPermission(admin.getRole(), "user:update_role")) {
            return ResponseEntity.status(403).body(Map.of("error", "无权限访问"));
        }

        var newRole = body.get("role");
        if (newRole == null || !VALID_ROLES.contains(newRole)) {
            return ResponseEntity.badRequest().body(Map.of("error", "无效的角色"));
        }

        var target = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("用户不存在"));

        // Tenant boundary check
        if (!"SUPER_ADMIN".equals(admin.getRole())) {
            var adminTenantId = admin.getTenant() != null ? admin.getTenant().getId() : null;
            var targetTenantId = target.getTenant() != null ? target.getTenant().getId() : null;
            if (adminTenantId == null || !adminTenantId.equals(targetTenantId)) {
                return ResponseEntity.status(403).body(Map.of("error", "无权操作该用户"));
            }
        }

        // Role hierarchy enforcement
        if ("SUPER_ADMIN".equals(newRole) && !"SUPER_ADMIN".equals(admin.getRole())) {
            return ResponseEntity.status(403).body(Map.of("error", "仅超级管理员可以设置超级管理员角色"));
        }
        if ("TENANT_ADMIN".equals(newRole) && !"SUPER_ADMIN".equals(admin.getRole())) {
            return ResponseEntity.status(403).body(Map.of("error", "仅超级管理员可以设置租户管理员角色"));
        }
        // Tenant admin cannot modify super admin
        if ("SUPER_ADMIN".equals(target.getRole()) && !"SUPER_ADMIN".equals(admin.getRole())) {
            return ResponseEntity.status(403).body(Map.of("error", "无权修改超级管理员"));
        }

        target.setRole(newRole);
        userRepository.save(target);
        log.info("角色更新: userId={}, newRole={}, 操作者: {}", id, newRole, admin.getUsername());
        operationLogService.log(admin.getId(), admin.getUsername(), "user:update_role", "user", id,
                "更新用户 " + target.getUsername() + " 的角色为 " + newRole, request,
                admin.getTenant() != null ? admin.getTenant().getId() : null);
        return ResponseEntity.ok(Map.of("message", "角色已更新"));
    }

    @DeleteMapping("/users/{id}")
    public ResponseEntity<?> deleteUser(@PathVariable Long id,
                                        @RequestHeader("Authorization") String authHeader,
                                        HttpServletRequest request) {
        var admin = resolveUser(authHeader);
        if (!permissionService.hasPermission(admin.getRole(), "user:create")) {
            return ResponseEntity.status(403).body(Map.of("error", "无权限访问"));
        }

        var target = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("用户不存在"));

        // Tenant boundary check
        if (!"SUPER_ADMIN".equals(admin.getRole())) {
            var adminTenantId = admin.getTenant() != null ? admin.getTenant().getId() : null;
            var targetTenantId = target.getTenant() != null ? target.getTenant().getId() : null;
            if (adminTenantId == null || !adminTenantId.equals(targetTenantId)) {
                return ResponseEntity.status(403).body(Map.of("error", "无权操作该用户"));
            }
        }

        if (admin.getId().equals(id)) {
            return ResponseEntity.badRequest().body(Map.of("error", "不能删除自己"));
        }
        if ("SUPER_ADMIN".equals(target.getRole()) && !"SUPER_ADMIN".equals(admin.getRole())) {
            return ResponseEntity.status(403).body(Map.of("error", "无权删除超级管理员"));
        }

        userRepository.deleteById(id);
        log.info("用户删除: userId={}, username={}, 操作者: {}", id, target.getUsername(), admin.getUsername());
        operationLogService.log(admin.getId(), admin.getUsername(), "user:delete", "user", id,
                "删除用户 " + target.getUsername(), request,
                admin.getTenant() != null ? admin.getTenant().getId() : null);
        return ResponseEntity.ok(Map.of("message", "用户已删除"));
    }

    private User resolveUser(String authHeader) {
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
