package com.exameditor.dto;

public class AuthResponse {
    private String token;
    private Long userId;
    private String username;
    private String nickname;
    private String role;
    private Long tenantId;
    private String tenantName;

    public AuthResponse() {}

    public AuthResponse(String token, Long userId, String username, String nickname, String role, Long tenantId, String tenantName) {
        this.token = token;
        this.userId = userId;
        this.username = username;
        this.nickname = nickname;
        this.role = role;
        this.tenantId = tenantId;
        this.tenantName = tenantName;
    }

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
    public String getTenantName() { return tenantName; }
    public void setTenantName(String tenantName) { this.tenantName = tenantName; }
}
