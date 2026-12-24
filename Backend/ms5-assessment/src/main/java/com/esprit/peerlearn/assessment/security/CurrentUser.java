package com.esprit.peerlearn.assessment.security;

/** Utilisateur connecte, lu dans le JWT par CurrentUserResolver. */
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
