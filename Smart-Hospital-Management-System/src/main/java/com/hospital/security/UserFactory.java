package com.hospital.security;

public interface UserFactory {

        User createUser(String id, String username, String passwordHash, Role role);
}
