package com.peerlearn.analytics.security;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.peerlearn.analytics.exception.AccessDeniedException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.annotation.RequestScope;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;

/**
 * Resolves caller identity from either Gateway-forwarded headers (X-User-Id, X-User-Role)
 * or directly from an Authorization: Bearer JWT token issued by MS1 Auth / Keycloak.
 */
@RequestScope
public class HeaderCurrentUserProvider implements CurrentUserProvider {

    private static final String HMAC_ALG = "HmacSHA256";
    private static final Base64.Encoder URL_ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder URL_DECODER = Base64.getUrlDecoder();

    private final Long userId;
    private final String role;

    public HeaderCurrentUserProvider(HttpServletRequest request) {
        this(request, null, null, null);
    }

    public HeaderCurrentUserProvider(
            HttpServletRequest request,
            ObjectMapper objectMapper,
            String jwtSecret,
            KeycloakTokenVerifier keycloak
    ) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ") && objectMapper != null) {
            Map<String, Object> claims;
            try {
                claims = parseJwt(authHeader.substring(7).trim(), objectMapper, jwtSecret, keycloak);
            } catch (AccessDeniedException e) {
                // jeton refuse : appelant anonyme, le controle de role repond 403
                claims = Map.of();
            }
            this.userId = claims.get("accountId") instanceof Number n ? n.longValue() : null;
            this.role = extractRole(claims);
            return;
        }

        if (keycloak != null && keycloak.isEnabled()) {
            // mode Keycloak : les en-tetes X-User-* ne sont pas crus, seul le jeton compte
            this.userId = null;
            this.role = null;
            return;
        }

        String rawId = request.getHeader("X-User-Id");
        this.userId = (rawId != null && !rawId.isBlank()) ? parseLong(rawId) : null;
        String rawRole = request.getHeader("X-User-Role");
        this.role = (rawRole != null && !rawRole.isBlank()) ? rawRole.toUpperCase() : null;
    }

    private Map<String, Object> parseJwt(String token, ObjectMapper objectMapper, String secret, KeycloakTokenVerifier keycloak) {
        if (keycloak != null && keycloak.isEnabled()) {
            try {
                return keycloak.verify(token);
            } catch (Exception ex) {
                throw new AccessDeniedException("Invalid or expired Keycloak token");
            }
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            throw new AccessDeniedException("Malformed Bearer JWT token");
        }
        try {
            if (secret != null && !secret.isBlank()) {
                Mac mac = Mac.getInstance(HMAC_ALG);
                mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_ALG));
                String expectedSig = URL_ENCODER.encodeToString(
                        mac.doFinal((parts[0] + "." + parts[1]).getBytes(StandardCharsets.UTF_8)));
                if (!MessageDigest.isEqual(
                        expectedSig.getBytes(StandardCharsets.UTF_8),
                        parts[2].getBytes(StandardCharsets.UTF_8))) {
                    throw new AccessDeniedException("Invalid JWT signature");
                }
            }

            String payloadJson = new String(URL_DECODER.decode(parts[1]), StandardCharsets.UTF_8);
            Map<String, Object> claims = objectMapper.readValue(payloadJson, new TypeReference<>() {});

            Object expObj = claims.get("exp");
            if (expObj instanceof Number expNum && Instant.now().getEpochSecond() >= expNum.longValue()) {
                throw new AccessDeniedException("JWT token has expired");
            }
            return claims;
        } catch (AccessDeniedException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new AccessDeniedException("Invalid Bearer JWT token");
        }
    }

    private String extractRole(Map<String, Object> claims) {
        Object directRole = claims.get("role");
        if (directRole != null && !String.valueOf(directRole).isBlank()) {
            return String.valueOf(directRole).toUpperCase();
        }
        Object realmAccess = claims.get("realm_access");
        if (realmAccess instanceof Map<?, ?> map) {
            Object rolesObj = map.get("roles");
            if (rolesObj instanceof List<?> roles) {
                for (String candidate : List.of("ADMIN", "TEACHER", "STUDENT")) {
                    for (Object r : roles) {
                        if (candidate.equalsIgnoreCase(String.valueOf(r))) {
                            return candidate;
                        }
                    }
                }
            }
        }
        return null;
    }

    private Long parseLong(String s) {
        try {
            return Long.parseLong(s.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @Override
    public Long getUserId() {
        return userId;
    }

    @Override
    public String getRole() {
        return role;
    }
}
