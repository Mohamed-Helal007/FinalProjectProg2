package com.hospital.security;

@FunctionalInterface
public interface HospitalOperation<R> {

        R execute(UserSession session);
}
