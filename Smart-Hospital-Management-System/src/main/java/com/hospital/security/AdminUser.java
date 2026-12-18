package com.hospital.security;

import java.util.Set;

public class AdminUser extends User {

    public AdminUser(String userId, String username, String passwordHash, Set<Permission> permissions) {
        super(userId, username, passwordHash, Role.ADMINISTRATOR, permissions);
    }
}
