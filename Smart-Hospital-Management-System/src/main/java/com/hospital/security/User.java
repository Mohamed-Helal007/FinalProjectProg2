package com.hospital.security;

import com.hospital.core.BaseEntity;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

public abstract class User extends BaseEntity {

    private final String username;
    private String passwordHash;
    private final Role role;
    private final Set<Permission> permissions;
    private boolean active;

    protected User(String userId, String username, String passwordHash, Role role, Set<Permission> permissions) {
        super(userId);
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username must not be blank.");
        }
        if (passwordHash == null || passwordHash.isBlank()) {
            throw new IllegalArgumentException("Password hash must not be blank.");
        }
        if (role == null) {
            throw new IllegalArgumentException("Role must not be null.");
        }
        this.username = username.trim();
        this.passwordHash = passwordHash.trim();
        this.role = role;
        this.permissions = permissions == null || permissions.isEmpty()
                ? EnumSet.noneOf(Permission.class)
                : EnumSet.copyOf(permissions);
        this.active = true;
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void updatePasswordHash(String newPasswordHash) {
        if (newPasswordHash == null || newPasswordHash.isBlank()) {
            throw new IllegalArgumentException("New password hash must not be blank.");
        }
        this.passwordHash = newPasswordHash.trim();
        touch();
    }

    public Role getRole() {
        return role;
    }

    public Set<Permission> getPermissions() {
        return Collections.unmodifiableSet(permissions);
    }

    public boolean hasPermission(Permission permission) {
        return active && permission != null && permissions.contains(permission);
    }

    public boolean isActive() {
        return active;
    }

    public void deactivate() {
        this.active = false;
        touch();
    }

    public void activate() {
        this.active = true;
        touch();
    }
}
