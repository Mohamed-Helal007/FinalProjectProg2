package com.hospital.security;

import java.time.LocalDateTime;
import java.util.UUID;

public final class UserSession {

    private final String sessionId;
    private final User user;
    private final LocalDateTime loginTime;
    private boolean active;

    public UserSession(User user) {
        if (user == null) {
            throw new IllegalArgumentException("Authenticated user must not be null.");
        }
        this.sessionId = "SES-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        this.user = user;
        this.loginTime = LocalDateTime.now();
        this.active = true;
    }

    public String getSessionId() {
        return sessionId;
    }

    public User getUser() {
        return user;
    }

    public Role getRole() {
        return user.getRole();
    }

    public LocalDateTime getLoginTime() {
        return loginTime;
    }

    public boolean isValid() {
        return active && user.isActive();
    }

    public void invalidate() {
        this.active = false;
    }
}
