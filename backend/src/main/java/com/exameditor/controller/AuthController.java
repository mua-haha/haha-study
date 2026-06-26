package com.exameditor.controller;

import com.exameditor.dto.AuthResponse;
import com.exameditor.dto.ChangePasswordDTO;
import com.exameditor.dto.LoginDTO;
import com.exameditor.dto.RegisterDTO;
import com.exameditor.model.User;
import com.exameditor.repository.UserRepository;
import com.exameditor.service.AuthService;
import com.exameditor.config.JwtUtil;
import io.jsonwebtoken.Claims;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthController(AuthService authService, UserRepository userRepository,
                          PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.authService = authService;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterDTO dto) {
        try {
            var user = new User(
                    null,
                    dto.getUsername(),
                    passwordEncoder.encode(dto.getPassword()),
                    dto.getNickname() != null ? dto.getNickname() : dto.getUsername(),
                    "USER"
            );
            user = userRepository.save(user);

            Long tenantId = user.getTenant() != null ? user.getTenant().getId() : null;
            String tenantName = user.getTenant() != null ? user.getTenant().getName() : null;
            String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole(), tenantId);
            return ResponseEntity.ok(new AuthResponse(token, user.getId(), user.getUsername(),
                    user.getNickname(), user.getRole(), tenantId, tenantName));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginDTO dto) {
        try {
            var resp = authService.login(dto);
            return ResponseEntity.ok(resp);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", "用户名或密码错误"));
        }
    }

    @PutMapping("/password")
    public ResponseEntity<?> changePassword(@RequestHeader("Authorization") String authHeader,
                                             @Valid @RequestBody ChangePasswordDTO dto) {
        try {
            String token = authHeader.replace("Bearer ", "");
            Claims claims = jwtUtil.parseToken(token);
            Long userId = claims.get("userId", Long.class);
            authService.changePassword(userId, dto);
            return ResponseEntity.ok(Map.of("message", "密码修改成功"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/me")
    public ResponseEntity<?> me(@RequestHeader("Authorization") String authHeader) {
        try {
            String token = authHeader.replace("Bearer ", "");
            var claims = jwtUtil.parseToken(token);
            Long userId = claims.get("userId", Long.class);
            return ResponseEntity.ok(authService.getMe(userId));
        } catch (Exception e) {
            return ResponseEntity.status(401).body(Map.of("error", "登录已过期，请重新登录"));
        }
    }

    @PutMapping("/profile")
    public ResponseEntity<?> updateProfile(@RequestHeader("Authorization") String authHeader,
                                            @RequestBody Map<String, String> body) {
        try {
            String token = authHeader.replace("Bearer ", "");
            var claims = jwtUtil.parseToken(token);
            Long userId = claims.get("userId", Long.class);
            var user = userRepository.findById(userId)
                    .orElseThrow(() -> new RuntimeException("用户不存在"));
            if (body.containsKey("nickname")) {
                user.setNickname(body.get("nickname"));
            }
            if (body.containsKey("avatar")) {
                // avatar field is not in entity yet, store in nickname if needed
                // For now, just ignore if field doesn't exist
            }
            userRepository.save(user);
            Long tenantId = user.getTenant() != null ? user.getTenant().getId() : null;
            String tenantName = user.getTenant() != null ? user.getTenant().getName() : null;
            String newToken = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole(), tenantId);
            return ResponseEntity.ok(new AuthResponse(newToken, user.getId(), user.getUsername(),
                    user.getNickname(), user.getRole(), tenantId, tenantName));
        } catch (Exception e) {
            return ResponseEntity.status(401).body(Map.of("error", "登录已过期，请重新登录"));
        }
    }
}
