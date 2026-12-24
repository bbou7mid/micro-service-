package com.peerlearn.auth.security;

import com.peerlearn.auth.exception.UnauthorizedException;
import jakarta.servlet.http.HttpServletRequest;

/**
 * Resolves the caller identity from either an {@code Authorization: Bearer <jwt>} header
 * or Gateway-forwarded headers ({@code X-User-Id}, {@code X-User-Role}, {@code X-User-Email},
 * {@code X-User-Keycloak-Id}).
 */
public class HeaderAndJwtCurrentUserProvider implements CurrentUserProvider {

    private final Long userId;
    private final String keycloakId;
    private final String email;
    private final String role;

    public HeaderAndJwtCurrentUserProvider(HttpServletRequest request, JwtService jwtService) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7).trim();
            JwtService.JwtClaims claims;
            try {
                claims = jwtService.parseAndValidate(token);
            } catch (UnauthorizedException e) {
                // jeton refuse : appelant anonyme, RoleGuard repond 401 ou 403
                claims = new JwtService.JwtClaims(null, null, null, null);
            }
            this.userId = claims.accountId();
            this.keycloakId = claims.keycloakId();
            this.email = claims.email();
            this.role = claims.role();
            return;
        }

        if (jwtService.isKeycloakEnabled()) {
            // mode Keycloak : les en-tetes X-User-* ne sont pas crus, seul le jeton compte
            this.userId = null;
            this.keycloakId = null;
            this.email = null;
            this.role = null;
            return;
        }

        this.userId = parseLong(request.getHeader("X-User-Id"));
        this.keycloakId = trimToNull(request.getHeader("X-User-Keycloak-Id"));
        this.email = trimToNull(request.getHeader("X-User-Email"));
        String rawRole = trimToNull(request.getHeader("X-User-Role"));
        this.role = rawRole != null ? rawRole.toUpperCase() : null;
    }

    private Long parseLong(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(s.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String trimToNull(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        return s.trim();
    }

    @Override
    public Long getUserId() {
        return userId;
    }

    @Override
    public String getKeycloakId() {
        return keycloakId;
    }

    @Override
    public String getEmail() {
        return email;
    }

    @Override
    public String getRole() {
        return role;
    }
}
