package com.peerlearn.auth.security;

import com.peerlearn.auth.exception.AccessDeniedException;
import com.peerlearn.auth.exception.UnauthorizedException;

import java.util.Arrays;
import java.util.Set;

/**
 * Lightweight role and authentication guard used by controllers.
 */
public final class RoleGuard {

    private static final Set<String> KNOWN_ROLES = Set.of("STUDENT", "TEACHER", "ADMIN");

    private RoleGuard() {
    }

    public static void requireRole(CurrentUserProvider user, String... allowedRoles) {
        String role = user.getRole();
        if (role == null || role.isBlank()) {
            throw new AccessDeniedException(
                    "Missing or empty role (provide Bearer JWT or X-User-Role header). Allowed roles: "
                            + Arrays.toString(allowedRoles));
        }
        if (!KNOWN_ROLES.contains(role)) {
            throw new AccessDeniedException(
                    "Unknown role '" + role + "'. Allowed roles: " + Arrays.toString(allowedRoles));
        }
        for (String allowed : allowedRoles) {
            if (role.equalsIgnoreCase(allowed)) {
                return;
            }
        }
        throw new AccessDeniedException(
                "Role '" + role + "' is not authorized. Required: " + Arrays.toString(allowedRoles));
    }

    public static void requireAuthenticated(CurrentUserProvider user) {
        if (!user.isAuthenticated()) {
            throw new UnauthorizedException(
                    "Authentication required. Provide Authorization: Bearer <token> or X-User-Id / X-User-Email header.");
        }
    }
}
