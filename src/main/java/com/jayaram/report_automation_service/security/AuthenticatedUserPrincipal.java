package com.jayaram.report_automation_service.security;

public class AuthenticatedUserPrincipal {

    private final Long userId;
    private final String username;
    private final String email;

    public AuthenticatedUserPrincipal(Long userId, String username, String email) {
        this.userId = userId;
        this.username = username;
        this.email = email;
    }

    public Long getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public String getEmail() {
        return email;
    }

    @Override
    public String toString() {
        if (email != null && !email.isBlank()) {
            return email;
        }
        if (username != null && !username.isBlank()) {
            return username;
        }
        return userId != null ? userId.toString() : "";
    }
}
