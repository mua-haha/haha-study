package com.exameditor.service;

import com.exameditor.dto.AuthResponse;
import com.exameditor.dto.ChangePasswordDTO;
import com.exameditor.dto.LoginDTO;
import com.exameditor.dto.RegisterDTO;
import com.exameditor.model.LoginLog;
import com.exameditor.model.User;
import com.exameditor.repository.LoginLogRepository;
import com.exameditor.repository.UserRepository;
import com.exameditor.config.JwtUtil;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final LoginLogRepository loginLogRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;

    public AuthService(UserRepository userRepository,
                       LoginLogRepository loginLogRepository,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager,
                       JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.loginLogRepository = loginLogRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtUtil = jwtUtil;
    }

    public AuthResponse register(RegisterDTO dto, User creator) {
        if (userRepository.existsByUsername(dto.getUsername())) {
            throw new RuntimeException("用户名已存在");
        }

        var user = new User(
                creator.getTenant(),
                dto.getUsername(),
                passwordEncoder.encode(dto.getPassword()),
                dto.getNickname() != null ? dto.getNickname() : dto.getUsername(),
                "USER"
        );
        user = userRepository.save(user);

        return buildResponse(user);
    }

    public AuthResponse login(LoginDTO dto) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(dto.getUsername(), dto.getPassword())
            );

            var user = userRepository.findByUsername(dto.getUsername())
                    .orElseThrow(() -> new RuntimeException("用户不存在"));

            if (!user.getEnabled()) {
                throw new RuntimeException("账号已被禁用，请联系管理员");
            }

            if (user.getTenant() != null && !user.getTenant().getEnabled()) {
                throw new RuntimeException("所属租户已被禁用，请联系管理员");
            }

            Long tenantId = user.getTenant() != null ? user.getTenant().getId() : null;
            loginLogRepository.save(new LoginLog(user.getId(), user.getUsername(), "unknown", "SUCCESS", tenantId));

            return buildResponse(user);
        } catch (Exception e) {
            var user = userRepository.findByUsername(dto.getUsername()).orElse(null);
            Long tenantId = user != null && user.getTenant() != null ? user.getTenant().getId() : null;
            loginLogRepository.save(new LoginLog(
                    user != null ? user.getId() : 0L,
                    dto.getUsername(),
                    "unknown",
                    "FAILED",
                    tenantId
            ));
            throw e;
        }
    }

    public AuthResponse getMe(Long userId) {
        var user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("用户不存在"));

        if (!user.getEnabled()) {
            throw new RuntimeException("账号已被禁用");
        }

        if (user.getTenant() != null && !user.getTenant().getEnabled()) {
            throw new RuntimeException("所属租户已被禁用");
        }

        return buildResponse(user);
    }

    public void changePassword(Long userId, ChangePasswordDTO dto) {
        var user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("用户不存在"));

        if (!passwordEncoder.matches(dto.getCurrentPassword(), user.getPassword())) {
            throw new RuntimeException("当前密码不正确");
        }

        if (!dto.getNewPassword().equals(dto.getConfirmPassword())) {
            throw new RuntimeException("两次输入的密码不一致");
        }

        user.setPassword(passwordEncoder.encode(dto.getNewPassword()));
        userRepository.save(user);
    }

    private AuthResponse buildResponse(User user) {
        Long tenantId = user.getTenant() != null ? user.getTenant().getId() : null;
        String tenantName = user.getTenant() != null ? user.getTenant().getName() : null;
        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole(), tenantId);
        return new AuthResponse(token, user.getId(), user.getUsername(), user.getNickname(), user.getRole(), tenantId, tenantName);
    }
}
