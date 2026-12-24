package com.esprit.peerlearn.assessment.security;

/**
 * Represents the current authenticated user.
 * TO BE REPLACED: This temporary implementation reads from X-User-* headers.
 * Future integration: Extract from JWT roles via Keycloak.
 */
public record CurrentUser(
    Long userId,
    String role
) {
    public boolean hasRole(String requiredRole) {
        return role != null && role.equalsIgnoreCase(requiredRole);
    }

    public boolean hasAnyRole(String... roles) {
        if (role == null) return false;
        for (String r : roles) {
            if (role.equalsIgnoreCase(r)) return true;
        }
        return false;
    }
}
