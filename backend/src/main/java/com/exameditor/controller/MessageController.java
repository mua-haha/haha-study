package com.exameditor.controller;

import com.exameditor.model.Message;
import com.exameditor.service.MessageService;
import com.exameditor.config.JwtUtil;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/messages")
public class MessageController {

    private final MessageService messageService;
    private final JwtUtil jwtUtil;

    public MessageController(MessageService messageService, JwtUtil jwtUtil) {
        this.messageService = messageService;
        this.jwtUtil = jwtUtil;
    }

    @GetMapping
    public ResponseEntity<?> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) Boolean isRead,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {

        var userInfo = resolveUser(authHeader);
        if (userInfo == null) {
            return ResponseEntity.status(401).body(Map.of("error", "未登录"));
        }

        Long userId = (Long) userInfo[0];
        String role = (String) userInfo[1];
        Long tenantId = (Long) userInfo[2];

        Page<Message> messages = messageService.search(userId, role, tenantId, keyword, type, isRead, page, size);

        return ResponseEntity.ok(Map.of(
                "content", messages.getContent(),
                "totalElements", messages.getTotalElements(),
                "totalPages", messages.getTotalPages(),
                "currentPage", messages.getNumber()
        ));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<?> unreadCount(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {

        var userInfo = resolveUser(authHeader);
        if (userInfo == null) {
            return ResponseEntity.status(401).body(Map.of("error", "未登录"));
        }

        Long userId = (Long) userInfo[0];
        long count = messageService.countUnread(userId);
        return ResponseEntity.ok(Map.of("count", count));
    }

    @PutMapping("/{id}/read")
    public ResponseEntity<?> markAsRead(
            @PathVariable Long id,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {

        var userInfo = resolveUser(authHeader);
        if (userInfo == null) {
            return ResponseEntity.status(401).body(Map.of("error", "未登录"));
        }

        Long userId = (Long) userInfo[0];
        messageService.markAsRead(userId, id);
        return ResponseEntity.ok(Map.of("message", "已标记为已读"));
    }

    @PutMapping("/read-all")
    public ResponseEntity<?> markAllAsRead(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {

        var userInfo = resolveUser(authHeader);
        if (userInfo == null) {
            return ResponseEntity.status(401).body(Map.of("error", "未登录"));
        }

        Long userId = (Long) userInfo[0];
        messageService.markAllAsRead(userId);
        return ResponseEntity.ok(Map.of("message", "已全部标记为已读"));
    }

    @DeleteMapping
    public ResponseEntity<?> delete(
            @RequestBody List<Long> ids,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {

        var userInfo = resolveUser(authHeader);
        if (userInfo == null) {
            return ResponseEntity.status(401).body(Map.of("error", "未登录"));
        }

        Long userId = (Long) userInfo[0];
        messageService.deleteByIds(userId, ids);
        return ResponseEntity.ok(Map.of("message", "已删除"));
    }

    private Object[] resolveUser(String authHeader) {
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
}
