package com.hospital.security;

import com.hospital.exception.UnauthorizedOperationException;

import java.util.Objects;
import java.util.Set;

public class AuthorizedServiceProxy {

    private final AuthService authService;

    public AuthorizedServiceProxy(AuthService authService) {
        this.authService = Objects.requireNonNull(authService, "AuthService must not be null.");
    }

        public <R> R executeWithAuth(UserSession session,
                                 Permission requiredPermission,
                                 HospitalOperation<R> operation) {
        Objects.requireNonNull(requiredPermission, "Required permission must not be null.");
        Objects.requireNonNull(operation, "Operation must not be null.");

        verifyActiveSession(session);
        if (!session.getUser().hasPermission(requiredPermission)) {
            throw new UnauthorizedOperationException(
                    "Role " + session.getRole() + " is not authorized for permission: " + requiredPermission);
        }
        return operation.execute(session);
    }

        public <R> R executeWithAnyAuth(UserSession session,
                                    Set<Permission> allowedPermissions,
                                    HospitalOperation<R> operation) {
        Objects.requireNonNull(allowedPermissions, "Allowed permissions must not be null.");
        Objects.requireNonNull(operation, "Operation must not be null.");

        verifyActiveSession(session);
        boolean permitted = allowedPermissions.stream().anyMatch(p -> session.getUser().hasPermission(p));
        if (!permitted) {
            throw new UnauthorizedOperationException(
                    "Role " + session.getRole() + " lacks required permissions: " + allowedPermissions);
        }
        return operation.execute(session);
    }

    private void verifyActiveSession(UserSession session) {
        if (session == null || !authService.isSessionValid(session)) {
            throw new UnauthorizedOperationException("Authentication required: session is missing or expired.");
        }
    }
}
