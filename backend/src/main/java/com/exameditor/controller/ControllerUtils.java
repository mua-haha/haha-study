package com.exameditor.controller;

import com.exameditor.model.User;
import com.exameditor.repository.UserRepository;
import com.exameditor.config.JwtUtil;
import com.exameditor.service.OperationLogService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

@Component
public class ControllerUtils {

    private final UserRepository userRepository;
    private final JwtUtil jwtUtil;
    private final OperationLogService operationLogService;

    public ControllerUtils(UserRepository userRepository, JwtUtil jwtUtil, OperationLogService operationLogService) {
        this.userRepository = userRepository;
        this.jwtUtil = jwtUtil;
        this.operationLogService = operationLogService;
    }

    public User resolveUser(String authHeader) {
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

    public Object[] resolveUserClaims(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return null;
        }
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

    public void logOperation(User user, String action, String targetType, Long targetId, String detail, HttpServletRequest request) {
        Long tenantId = user.getTenant() != null ? user.getTenant().getId() : null;
        operationLogService.log(user.getId(), user.getUsername(), action, targetType, targetId, detail, request, tenantId);
    }
}
