package com.hospital.security;

import java.util.Set;

public class ReceptionistUser extends User {

    public ReceptionistUser(String userId, String username, String passwordHash, Set<Permission> permissions) {
        super(userId, username, passwordHash, Role.RECEPTIONIST, permissions);
    }
}
