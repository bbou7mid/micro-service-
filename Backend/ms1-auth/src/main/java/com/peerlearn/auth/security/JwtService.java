package com.peerlearn.auth.security;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.peerlearn.auth.entity.Account;
import com.peerlearn.auth.exception.UnauthorizedException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lightweight HS256 JWT service used in standalone mode (and for parsing JWT claims).
 * Tokens mirror Keycloak's claim structure (sub, email, accountId, realm_access.roles).
 */
@Service
public class JwtService {

    private static final String HMAC_ALG = "HmacSHA256";
    private static final Base64.Encoder URL_ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder URL_DECODER = Base64.getUrlDecoder();

    private final ObjectMapper objectMapper;
    private final byte[] secretBytes;
    private final long expirationSeconds;
    private final boolean keycloakEnabled;

    public JwtService(
            ObjectMapper objectMapper,
            @Value("${auth.jwt.secret:peerlearn-dev-secret-key-change-in-production-2026-mt41}") String secret,
            @Value("${auth.jwt.expiration-seconds:3600}") long expirationSeconds,
            @Value("${auth.keycloak.enabled:false}") boolean keycloakEnabled
    ) {
        this.objectMapper = objectMapper;
        this.secretBytes = secret.getBytes(StandardCharsets.UTF_8);
        this.expirationSeconds = expirationSeconds;
        this.keycloakEnabled = keycloakEnabled;
    }

    public record JwtClaims(
            Long accountId,
            String keycloakId,
            String email,
            String role
    ) {
    }

    public long getExpirationSeconds() {
        return expirationSeconds;
    }

    public String generateToken(Account account) {
        try {
            long now = Instant.now().getEpochSecond();
            long exp = now + expirationSeconds;

            Map<String, Object> header = Map.of("alg", "HS256", "typ", "JWT");

            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("sub", account.getKeycloakId());
            payload.put("accountId", account.getId());
            payload.put("email", account.getEmail());
            payload.put("role", account.getRole().name());
            payload.put("realm_access", Map.of("roles", List.of(account.getRole().name())));
            payload.put("iat", now);
            payload.put("exp", exp);

            String encodedHeader = URL_ENCODER.encodeToString(objectMapper.writeValueAsBytes(header));
            String encodedPayload = URL_ENCODER.encodeToString(objectMapper.writeValueAsBytes(payload));
            String signingInput = encodedHeader + "." + encodedPayload;
            String signature = sign(signingInput);
            return signingInput + "." + signature;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to generate JWT token", e);
        }
    }

    public JwtClaims parseAndValidate(String token) {
        if (token == null || token.isBlank()) {
            throw new UnauthorizedException("Empty JWT token");
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            throw new UnauthorizedException("Malformed JWT token");
        }

        try {
            String headerJson = new String(URL_DECODER.decode(parts[0]), StandardCharsets.UTF_8);
            Map<String, Object> header = objectMapper.readValue(headerJson, new TypeReference<>() {});
            String alg = String.valueOf(header.getOrDefault("alg", ""));

            if (!keycloakEnabled || "HS256".equals(alg)) {
                String expectedSig = sign(parts[0] + "." + parts[1]);
                if (!MessageDigest.isEqual(
                        expectedSig.getBytes(StandardCharsets.UTF_8),
                        parts[2].getBytes(StandardCharsets.UTF_8))) {
                    throw new UnauthorizedException("Invalid JWT signature");
                }
            }

            String payloadJson = new String(URL_DECODER.decode(parts[1]), StandardCharsets.UTF_8);
            Map<String, Object> claims = objectMapper.readValue(payloadJson, new TypeReference<>() {});

            Object expObj = claims.get("exp");
            if (expObj instanceof Number expNum) {
                if (Instant.now().getEpochSecond() >= expNum.longValue()) {
                    throw new UnauthorizedException("JWT token has expired");
                }
            }

            Long accountId = claims.get("accountId") instanceof Number n ? n.longValue() : null;
            String sub = claims.get("sub") != null ? String.valueOf(claims.get("sub")) : null;
            String email = claims.get("email") != null ? String.valueOf(claims.get("email")) : null;
            String role = extractRole(claims);

            return new JwtClaims(accountId, sub, email, role);
        } catch (UnauthorizedException e) {
            throw e;
        } catch (Exception e) {
            throw new UnauthorizedException("Invalid JWT token");
        }
    }

    @SuppressWarnings("unchecked")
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

    private String sign(String data) throws Exception {
        Mac mac = Mac.getInstance(HMAC_ALG);
        mac.init(new SecretKeySpec(secretBytes, HMAC_ALG));
        byte[] sig = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        return URL_ENCODER.encodeToString(sig);
    }
}
