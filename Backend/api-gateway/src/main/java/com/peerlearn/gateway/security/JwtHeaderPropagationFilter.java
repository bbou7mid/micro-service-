package com.peerlearn.gateway.security;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;

/**
 * Propagates user identity headers (X-User-Id, X-User-Keycloak-Id, X-User-Email, X-User-Role)
 * extracted from Bearer JWT tokens issued by MS1 Auth (or Keycloak) to all downstream
 * microservices (MS1..MS7), making authentication uniform across the platform.
 */
@Component
public class JwtHeaderPropagationFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(JwtHeaderPropagationFilter.class);
    private static final String HMAC_ALG = "HmacSHA256";
    private static final Base64.Encoder URL_ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder URL_DECODER = Base64.getUrlDecoder();

    private final ObjectMapper objectMapper;
    private final byte[] secretBytes;
    private final KeycloakTokenVerifier keycloak;

    public JwtHeaderPropagationFilter(
            ObjectMapper objectMapper,
            @Value("${auth.jwt.secret:peerlearn-dev-secret-key-change-in-production-2026-mt41}") String secret,
            KeycloakTokenVerifier keycloak
    ) {
        this.objectMapper = objectMapper;
        this.secretBytes = secret.getBytes(StandardCharsets.UTF_8);
        this.keycloak = keycloak;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String authHeader = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            // Sans jeton, aucune identite ne doit atteindre les microservices :
            // on supprime les en-tetes X-User-* eventuellement forges par le client.
            ServerHttpRequest anonymous = exchange.getRequest().mutate()
                    .headers(headers -> {
                        headers.remove("X-User-Id");
                        headers.remove("X-User-Keycloak-Id");
                        headers.remove("X-User-Email");
                        headers.remove("X-User-Role");
                    })
                    .build();
            return chain.filter(exchange.mutate().request(anonymous).build());
        }

        String token = authHeader.substring(7).trim();
        Mono<Map<String, Object>> claims = Mono.fromCallable(() -> parseAndValidate(token));
        if (keycloak.isEnabled()) {
            // la lecture des cles publiques de Keycloak est bloquante
            claims = claims.subscribeOn(Schedulers.boundedElastic());
        }
        return claims
                .map(c -> withUserHeaders(exchange, c))
                .onErrorResume(InvalidJwtException.class,
                        ex -> unauthorized(exchange, ex.getMessage()).then(Mono.empty()))
                .flatMap(chain::filter);
    }

    private ServerWebExchange withUserHeaders(ServerWebExchange exchange, Map<String, Object> claims) {
        ServerHttpRequest.Builder mutated = exchange.getRequest().mutate()
                .headers(headers -> {
                    headers.remove("X-User-Id");
                    headers.remove("X-User-Keycloak-Id");
                    headers.remove("X-User-Email");
                    headers.remove("X-User-Role");
                });

        Object accountId = claims.get("accountId");
        if (accountId != null) {
            mutated.header("X-User-Id", String.valueOf(accountId));
        }
        Object sub = claims.get("sub");
        if (sub != null) {
            mutated.header("X-User-Keycloak-Id", String.valueOf(sub));
        }
        Object email = claims.get("email");
        if (email != null) {
            mutated.header("X-User-Email", String.valueOf(email));
        }
        String role = extractRole(claims);
        if (role != null) {
            mutated.header("X-User-Role", role);
        }

        return exchange.mutate().request(mutated.build()).build();
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }

    private Map<String, Object> parseAndValidate(String token) {
        if (token.isBlank()) {
            throw new InvalidJwtException("Empty Bearer JWT token");
        }
        if (keycloak.isEnabled()) {
            try {
                return keycloak.verify(token);
            } catch (Exception ex) {
                log.debug("Keycloak token rejected: {}", ex.getMessage());
                throw new InvalidJwtException("Invalid or expired Keycloak token");
            }
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            throw new InvalidJwtException("Malformed Bearer JWT token");
        }
        try {
            String expectedSig = sign(parts[0] + "." + parts[1]);
            if (!MessageDigest.isEqual(
                    expectedSig.getBytes(StandardCharsets.UTF_8),
                    parts[2].getBytes(StandardCharsets.UTF_8))) {
                throw new InvalidJwtException("Invalid JWT signature");
            }

            String payloadJson = new String(URL_DECODER.decode(parts[1]), StandardCharsets.UTF_8);
            Map<String, Object> claims = objectMapper.readValue(payloadJson, new TypeReference<>() {});

            Object expObj = claims.get("exp");
            if (expObj instanceof Number expNum && Instant.now().getEpochSecond() >= expNum.longValue()) {
                throw new InvalidJwtException("JWT token has expired");
            }
            return claims;
        } catch (InvalidJwtException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new InvalidJwtException("Invalid Bearer JWT token");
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

    private String sign(String data) throws Exception {
        Mac mac = Mac.getInstance(HMAC_ALG);
        mac.init(new SecretKeySpec(secretBytes, HMAC_ALG));
        return URL_ENCODER.encodeToString(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange, String message) {
        exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        byte[] body = ("{\"status\":401,\"error\":\"Unauthorized\",\"message\":\"" + message.replace("\"", "'") + "\"}")
                .getBytes(StandardCharsets.UTF_8);
        DataBuffer buffer = exchange.getResponse().bufferFactory().wrap(body);
        return exchange.getResponse().writeWith(Mono.just(buffer));
    }

    private static class InvalidJwtException extends RuntimeException {
        InvalidJwtException(String message) {
            super(message);
        }
    }
}
