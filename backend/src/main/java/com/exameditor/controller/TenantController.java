package com.exameditor.controller;

import com.exameditor.model.Tenant;
import com.exameditor.repository.TenantRepository;
import com.exameditor.repository.UserRepository;
import com.exameditor.service.PermissionService;
import com.exameditor.service.TenantService;
import com.exameditor.service.OperationLogService;
import com.exameditor.config.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/tenants")
public class TenantController {

    private static final Logger log = LoggerFactory.getLogger(TenantController.class);

    private final TenantService tenantService;
    private final PermissionService permissionService;
    private final TenantRepository tenantRepository;
    private final UserRepository userRepository;
    private final JwtUtil jwtUtil;
    private final OperationLogService operationLogService;

    public TenantController(TenantService tenantService,
                            PermissionService permissionService,
                            TenantRepository tenantRepository,
                            UserRepository userRepository,
                            JwtUtil jwtUtil,
                            OperationLogService operationLogService) {
        this.tenantService = tenantService;
        this.permissionService = permissionService;
        this.tenantRepository = tenantRepository;
        this.userRepository = userRepository;
        this.jwtUtil = jwtUtil;
        this.operationLogService = operationLogService;
    }

    @GetMapping
    public ResponseEntity<?> list(@RequestHeader("Authorization") String authHeader) {
        var info = resolve(authHeader);
        var role = (String) info[1];
        if (!permissionService.hasPermission(role, "tenant:list")) {
            return ResponseEntity.status(403).body(Map.of("error", "无权限访问"));
        }
        var tenants = tenantService.list();
        var result = tenants.stream().map(t -> {
            long userCount = userRepository.countByTenantId(t.getId());
            return (Object) Map.of(
                "id", t.getId(),
                "name", t.getName(),
                "code", t.getCode(),
                "enabled", t.getEnabled(),
                "createdAt", t.getCreatedAt().toString(),
                "userCount", userCount
            );
        }).collect(Collectors.toList());
        return ResponseEntity.ok(result);
    }

    @PutMapping("/{id}/enabled")
    public ResponseEntity<?> toggleEnabled(@PathVariable Long id,
                                            @RequestBody Map<String, Boolean> body,
                                            @RequestHeader("Authorization") String authHeader,
                                            HttpServletRequest request) {
        var info = resolve(authHeader);
        var role = (String) info[1];
        if (!"SUPER_ADMIN".equals(role)) {
            return ResponseEntity.status(403).body(Map.of("error", "仅超级管理员可以操作"));
        }
        var tenant = tenantRepository.findById(id).orElse(null);
        if (tenant == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "租户不存在"));
        }
        Boolean enabled = body.get("enabled");
        if (enabled == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "参数缺失"));
        }
        tenant.setEnabled(enabled);
        tenantRepository.save(tenant);
        log.info("租户状态变更: tenantId={}, enabled={}, 操作者: {}", id, enabled, info[0]);
        operationLogService.log((Long) info[0], null, "tenant:update", "tenant", id,
                "租户「" + tenant.getName() + "」" + (enabled ? "启用" : "禁用"), request, null);
        return ResponseEntity.ok(Map.of("message", "租户状态已更新", "enabled", enabled));
    }

    @PostMapping
    public ResponseEntity<?> create(@RequestBody Map<String, String> body,
                                    @RequestHeader("Authorization") String authHeader,
                                    HttpServletRequest request) {
        var info = resolve(authHeader);
        var role = (String) info[1];
        if (!permissionService.hasPermission(role, "tenant:create")) {
            return ResponseEntity.status(403).body(Map.of("error", "无权限访问"));
        }
        var name = body.get("name");
        var code = body.get("code");
        if (name == null || name.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "租户名称不能为空"));
        }
        if (code == null || code.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "租户编码不能为空"));
        }
        try {
            var tenant = tenantService.create(name, code);
            log.info("租户创建: name={}, code={}", name, code);
            operationLogService.log((Long) info[0], null, "tenant:create", "tenant", tenant.getId(),
                    "创建租户「" + name + "」", request, null);
            return ResponseEntity.ok(tenant);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getById(@PathVariable Long id,
                                     @RequestHeader("Authorization") String authHeader) {
        var info = resolve(authHeader);
        var role = (String) info[1];
        if (!permissionService.hasPermission(role, "tenant:list")) {
            return ResponseEntity.status(403).body(Map.of("error", "无权限访问"));
        }
        return ResponseEntity.ok(tenantService.findById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Long id,
                                    @RequestBody Map<String, String> body,
                                    @RequestHeader("Authorization") String authHeader) {
        var info = resolve(authHeader);
        var role = (String) info[1];
        if (!permissionService.hasPermission(role, "tenant:update")) {
            return ResponseEntity.status(403).body(Map.of("error", "无权限访问"));
        }
        var name = body.get("name");
        if (name == null || name.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "租户名称不能为空"));
        }
        return ResponseEntity.ok(tenantService.update(id, name));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id,
                                    @RequestHeader("Authorization") String authHeader,
                                    HttpServletRequest request) {
        var info = resolve(authHeader);
        var role = (String) info[1];
        if (!permissionService.hasPermission(role, "tenant:delete")) {
            return ResponseEntity.status(403).body(Map.of("error", "无权限访问"));
        }
        try {
            var tenant = tenantRepository.findById(id).orElse(null);
            tenantService.delete(id);
            log.info("租户删除: id={}", id);
            operationLogService.log((Long) info[0], null, "tenant:delete", "tenant", id,
                    "删除租户「" + (tenant != null ? tenant.getName() : id) + "」", request, null);
            return ResponseEntity.ok(Map.of("message", "已删除"));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/{id}/users")
    public ResponseEntity<?> listUsers(@PathVariable Long id,
                                       @RequestHeader("Authorization") String authHeader) {
        var info = resolve(authHeader);
        var role = (String) info[1];
        var tenantId = (Long) info[2];
        if (!permissionService.hasPermission(role, "user:list") ||
                (!"SUPER_ADMIN".equals(role) && !id.equals(tenantId))) {
            return ResponseEntity.status(403).body(Map.of("error", "无权限访问"));
        }
        return ResponseEntity.ok(tenantService.listUsers(id));
    }

    private Object[] resolve(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new RuntimeException("未登录");
        }
        try {
            var claims = jwtUtil.parseToken(authHeader.replace("Bearer ", ""));
            return new Object[]{
                    claims.get("userId", Long.class),
                    claims.get("role", String.class),
                    claims.get("tenantId", Long.class)
            };
        } catch (Exception e) {
            throw new RuntimeException("登录已过期，请重新登录");
        }
    }
}
