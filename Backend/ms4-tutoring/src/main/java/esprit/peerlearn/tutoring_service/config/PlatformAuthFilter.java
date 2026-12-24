package esprit.peerlearn.tutoring_service.config;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;

/**
 * Authentification plateforme PeerLearn, aligneee sur ms1-auth / ms6-analytics :
 * - soit un header X-User-Role/X-User-Id/X-User-Email/X-User-Keycloak-Id propage par l'API Gateway
 *   (issu du JWT),
 * - soit directement un Bearer JWT HS256 signe avec auth.jwt.secret (claims accountId, role,
 *   realm_access.roles). En mode Keycloak (auth.keycloak.enabled=true), un JWT non-HS256 est
 *   decode sans verification de signature, comme le fait la passerelle.
 */
public class PlatformAuthFilter extends OncePerRequestFilter {

    private static final String HMAC_ALG = "HmacSHA256";
    private static final Base64.Encoder URL_ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder URL_DECODER = Base64.getUrlDecoder();

    private final ObjectMapper objectMapper;
    private final byte[] secretBytes;
    private final boolean keycloakEnabled;

    public PlatformAuthFilter(
            ObjectMapper objectMapper,
            @Value("${auth.jwt.secret:peerlearn-dev-secret-key-change-in-production-2026-mt41}") String secret,
            @Value("${auth.keycloak.enabled:false}") boolean keycloakEnabled
    ) {
        this.objectMapper = objectMapper;
        this.secretBytes = secret.getBytes(StandardCharsets.UTF_8);
        this.keycloakEnabled = keycloakEnabled;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        if (SecurityContextHolder.getContext().getAuthentication() == null) {
            Map<String, Object> claims = resolveClaims(request);
            if (claims != null) {
                String role = extractRole(claims);
                if (role != null) {
                    Object rawId = claims.get("accountId");
                    Long accountId = rawId instanceof Number n ? Long.valueOf(n.longValue()) : null;
                    String email = claims.get("email") != null ? String.valueOf(claims.get("email")) : null;
                    var auth = new UsernamePasswordAuthenticationToken(
                            new AuthUser(accountId, email, role), null,
                            List.of(new SimpleGrantedAuthority("ROLE_" + role)));
                    SecurityContextHolder.getContext().setAuthentication(auth);
                }
            }
        }
        chain.doFilter(request, response);
    }

    private Map<String, Object> resolveClaims(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            try {
                return parseJwt(authHeader.substring(7).trim());
            } catch (Exception ignored) {
                // token invalide : on tente quand meme les headers X-User-* (mode passerelle)
            }
        }
        String role = request.getHeader("X-User-Role");
        if (role == null || role.isBlank()) {
            return null;
        }
        Map<String, Object> claims = new java.util.HashMap<>();
        claims.put("accountId", parseLong(request.getHeader("X-User-Id")));
        String email = request.getHeader("X-User-Email");
        if (email != null) {
            claims.put("email", email);
        }
        claims.put("role", role.toUpperCase());
        return claims;
    }

    private Map<String, Object> parseJwt(String token) throws Exception {
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            return null;
        }
        String headerJson = new String(URL_DECODER.decode(parts[0]), StandardCharsets.UTF_8);
        Map<String, Object> header = objectMapper.readValue(headerJson, new TypeReference<>() {});
        String alg = String.valueOf(header.getOrDefault("alg", ""));

        if (!keycloakEnabled || "HS256".equals(alg)) {
            String expectedSig = sign(parts[0] + "." + parts[1]);
            if (!MessageDigest.isEqual(
                    expectedSig.getBytes(StandardCharsets.UTF_8),
                    parts[2].getBytes(StandardCharsets.UTF_8))) {
                return null;
            }
        }

        String payloadJson = new String(URL_DECODER.decode(parts[1]), StandardCharsets.UTF_8);
        Map<String, Object> claims = objectMapper.readValue(payloadJson, new TypeReference<>() {});

        Object expObj = claims.get("exp");
        if (expObj instanceof Number expNum && Instant.now().getEpochSecond() >= expNum.longValue()) {
            return null;
        }
        return claims;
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

    private String sign(String data) throws Exception {
        Mac mac = Mac.getInstance(HMAC_ALG);
        mac.init(new SecretKeySpec(secretBytes, HMAC_ALG));
        return URL_ENCODER.encodeToString(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
    }

    private Long parseLong(String s) {
        try {
            return s == null ? null : Long.parseLong(s.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
