package com.hospital.security;

import java.util.Set;

public class DoctorUser extends User {

    public DoctorUser(String userId, String username, String passwordHash, Set<Permission> permissions) {
        super(userId, username, passwordHash, Role.DOCTOR, permissions);
    }
}
