package com.peerlearn.gateway.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class JwtHeaderPropagationFilterTest {

    private static final String SECRET = "peerlearn-dev-secret-key-change-in-production-2026-mt41";
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void validJwt_propagatesUserHeaders() throws Exception {
        JwtHeaderPropagationFilter filter = new JwtHeaderPropagationFilter(objectMapper, SECRET, new KeycloakTokenVerifier(false, "", ""));
        String jwt = createHs256Jwt(Map.of(
                "sub", "kc-uuid-1",
                "accountId", 3,
                "email", "student1@peerlearn.tn",
                "role", "STUDENT",
                "exp", Instant.now().getEpochSecond() + 3600
        ));

        MockServerHttpRequest request = MockServerHttpRequest.get("/api/analytics/students/3/progress")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt)
                .header("X-User-Role", "ADMIN") // spoofed header must be overwritten
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();
        GatewayFilterChain chain = ex -> {
            forwarded.set(ex);
            return Mono.empty();
        };

        filter.filter(exchange, chain).block();

        HttpHeaders headers = forwarded.get().getRequest().getHeaders();
        assertThat(headers.getFirst("X-User-Id")).isEqualTo("3");
        assertThat(headers.getFirst("X-User-Email")).isEqualTo("student1@peerlearn.tn");
        assertThat(headers.getFirst("X-User-Keycloak-Id")).isEqualTo("kc-uuid-1");
        assertThat(headers.getFirst("X-User-Role")).isEqualTo("STUDENT");
    }

    @Test
    void invalidJwt_returns401() throws Exception {
        JwtHeaderPropagationFilter filter = new JwtHeaderPropagationFilter(objectMapper, SECRET, new KeycloakTokenVerifier(false, "", ""));
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/analytics/dashboard")
                .header(HttpHeaders.AUTHORIZATION, "Bearer invalid.jwt.token")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        filter.filter(exchange, ex -> Mono.empty()).block();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void noBearer_stripsSpoofedUserHeaders() throws Exception {
        JwtHeaderPropagationFilter filter = new JwtHeaderPropagationFilter(objectMapper, SECRET, new KeycloakTokenVerifier(false, "", ""));
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/analytics/dashboard")
                .header("X-User-Role", "ADMIN")
                .header("X-User-Id", "1")
                .header("X-User-Email", "evil@x.tn")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();
        filter.filter(exchange, ex -> {
            forwarded.set(ex);
            return Mono.empty();
        }).block();

        HttpHeaders headers = forwarded.get().getRequest().getHeaders();
        assertThat(headers.containsKey("X-User-Role")).isFalse();
        assertThat(headers.containsKey("X-User-Id")).isFalse();
        assertThat(headers.containsKey("X-User-Email")).isFalse();
    }

    private String createHs256Jwt(Map<String, Object> payload) throws Exception {
        Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
        String h = encoder.encodeToString("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
        String p = encoder.encodeToString(objectMapper.writeValueAsBytes(payload));
        String input = h + "." + p;
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        String sig = encoder.encodeToString(mac.doFinal(input.getBytes(StandardCharsets.UTF_8)));
        return input + "." + sig;
    }
}
