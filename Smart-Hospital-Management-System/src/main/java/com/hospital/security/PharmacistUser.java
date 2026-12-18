package com.hospital.security;

import java.util.Set;

public class PharmacistUser extends User {

    public PharmacistUser(String userId, String username, String passwordHash, Set<Permission> permissions) {
        super(userId, username, passwordHash, Role.PHARMACIST, permissions);
    }
}
