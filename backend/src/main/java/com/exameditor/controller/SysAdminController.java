package com.exameditor.controller;

import com.exameditor.model.SysPermission;
import com.exameditor.model.SysRolePermission;
import com.exameditor.model.SystemConfig;
import com.exameditor.repository.SysPermissionRepository;
import com.exameditor.repository.SysRolePermissionRepository;
import com.exameditor.repository.SystemConfigRepository;
import com.exameditor.service.PermissionService;
import com.exameditor.config.JwtUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/sys")
public class SysAdminController {

    private static final Logger log = LoggerFactory.getLogger(SysAdminController.class);

    private final SysPermissionRepository permissionRepo;
    private final SysRolePermissionRepository rolePermRepo;
    private final SystemConfigRepository systemConfigRepo;
    private final PermissionService permissionService;
    private final JwtUtil jwtUtil;

    public SysAdminController(SysPermissionRepository permissionRepo,
                              SysRolePermissionRepository rolePermRepo,
                              SystemConfigRepository systemConfigRepo,
                              PermissionService permissionService,
                              JwtUtil jwtUtil) {
        this.permissionRepo = permissionRepo;
        this.rolePermRepo = rolePermRepo;
        this.systemConfigRepo = systemConfigRepo;
        this.permissionService = permissionService;
        this.jwtUtil = jwtUtil;
    }

    @GetMapping("/permissions")
    public ResponseEntity<?> listPermissions(@RequestHeader("Authorization") String authHeader) {
        var role = resolveRole(authHeader);
        if (!permissionService.hasPermission(role, "tenant:list")) {
            return ResponseEntity.status(403).body(Map.of("error", "无权限访问"));
        }
        return ResponseEntity.ok(permissionRepo.findAll());
    }

    @GetMapping("/role-permissions")
    public ResponseEntity<?> listRolePermissions(@RequestHeader("Authorization") String authHeader) {
        var role = resolveRole(authHeader);
        if (!permissionService.hasPermission(role, "tenant:list")) {
            return ResponseEntity.status(403).body(Map.of("error", "无权限访问"));
        }
        var allRoles = permissionService.getAllRoles();
        var result = allRoles.stream().collect(Collectors.toMap(
                r -> r,
                r -> permissionService.getPermissions(r)
        ));
        return ResponseEntity.ok(result);
    }

    @PutMapping("/role-permissions")
    @Transactional
    public ResponseEntity<?> updateRolePermissions(@RequestBody Map<String, Object> body,
                                                    @RequestHeader("Authorization") String authHeader) {
        var role = resolveRole(authHeader);
        if (!"SUPER_ADMIN".equals(role)) {
            return ResponseEntity.status(403).body(Map.of("error", "无权限访问"));
        }
        var roleName = (String) body.get("roleName");
        if (roleName == null || roleName.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "角色名不能为空"));
        }
        @SuppressWarnings("unchecked")
        var codes = (List<String>) body.get("permissionCodes");
        if (codes == null) codes = List.of();

        rolePermRepo.deleteByRoleName(roleName);
        for (var code : codes) {
            if (code != null && !code.isBlank()) {
                rolePermRepo.save(new SysRolePermission(roleName, code));
            }
        }
        permissionService.invalidateCache(roleName);
        log.info("角色权限更新: role={}, 操作者: {}", roleName, resolveRole(authHeader));

        return ResponseEntity.ok(Map.of("message", "已更新"));
    }

    @GetMapping("/settings")
    public ResponseEntity<?> getSettings(@RequestHeader("Authorization") String authHeader) {
        var role = resolveRole(authHeader);
        if (!"SUPER_ADMIN".equals(role)) {
            return ResponseEntity.status(403).body(Map.of("error", "无权限访问"));
        }
        var configs = systemConfigRepo.findAll();
        var result = configs.stream().collect(Collectors.toMap(
                SystemConfig::getConfigKey,
                SystemConfig::getConfigValue
        ));
        return ResponseEntity.ok(result);
    }

    @PutMapping("/settings")
    public ResponseEntity<?> updateSettings(@RequestBody Map<String, String> settings,
                                            @RequestHeader("Authorization") String authHeader) {
        var role = resolveRole(authHeader);
        if (!"SUPER_ADMIN".equals(role)) {
            return ResponseEntity.status(403).body(Map.of("error", "无权限访问"));
        }
        for (var entry : settings.entrySet()) {
            var existing = systemConfigRepo.findByConfigKey(entry.getKey());
            if (existing.isPresent()) {
                var config = existing.get();
                config.setConfigValue(entry.getValue());
                systemConfigRepo.save(config);
            } else {
                systemConfigRepo.save(new SystemConfig(entry.getKey(), entry.getValue()));
            }
        }
        log.info("系统设置更新, 操作者: {}", resolveRole(authHeader));
        return ResponseEntity.ok(Map.of("message", "设置已保存"));
    }

    private String resolveRole(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new RuntimeException("未登录");
        }
        try {
            var claims = jwtUtil.parseToken(authHeader.replace("Bearer ", ""));
            return claims.get("role", String.class);
        } catch (Exception e) {
            throw new RuntimeException("登录已过期，请重新登录");
        }
    }
}
