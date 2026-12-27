package com.peerlearn.analytics.security;

import com.peerlearn.analytics.exception.AccessDeniedException;

import java.util.Arrays;
import java.util.Set;

/**
 * Lightweight role guard used by controllers to enforce access control.
 * Throws AccessDeniedException (-> 403) on failure.
 */
public class RoleGuard {

    private static final Set<String> KNOWN_ROLES = Set.of("STUDENT", "TEACHER", "ADMIN");

    public static void requireRole(CurrentUserProvider user, String... allowedRoles) {
        String role = user.getRole();
        if (role == null || role.isBlank()) {
            throw new AccessDeniedException("Missing or empty X-User-Role header. Allowed roles: " + Arrays.toString(allowedRoles));
        }
        if (!KNOWN_ROLES.contains(role)) {
            throw new AccessDeniedException("Unknown role '" + role + "'. Allowed roles: " + Arrays.toString(allowedRoles));
        }
        for (String allowed : allowedRoles) {
            if (role.equalsIgnoreCase(allowed)) return;
        }
        throw new AccessDeniedException("Role '" + role + "' is not authorized. Required: " + Arrays.toString(allowedRoles));
    }

    /** Un etudiant ne voit que sa propre progression ; enseignant et administrateur voient tout. */
    public static void requireSelfOrStaff(CurrentUserProvider user, Long studentId) {
        requireAuthenticated(user);
        if ("STUDENT".equals(user.getRole()) && !studentId.equals(user.getUserId())) {
            throw new AccessDeniedException("A student can only see their own progress.");
        }
    }

    public static void requireAuthenticated(CurrentUserProvider user) {
        String role = user.getRole();
        if (role == null || role.isBlank()) {
            throw new AccessDeniedException("Missing or empty X-User-Role header. Please provide a valid role.");
        }
        if (!KNOWN_ROLES.contains(role)) {
            throw new AccessDeniedException("Unknown role '" + role + "'.");
        }
    }
}
