package com.hospital.security;

import java.util.Set;

public class AccountantUser extends User {

    public AccountantUser(String userId, String username, String passwordHash, Set<Permission> permissions) {
        super(userId, username, passwordHash, Role.ACCOUNTANT, permissions);
    }
}
