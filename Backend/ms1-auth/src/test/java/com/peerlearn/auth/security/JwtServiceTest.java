package com.peerlearn.auth.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.peerlearn.auth.entity.Account;
import com.peerlearn.auth.entity.Role;
import com.peerlearn.auth.exception.UnauthorizedException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void generateAndParseToken_roundTripsClaims() throws Exception {
        JwtService jwtService = new JwtService(objectMapper, "test-secret-key-for-unit-tests-2026", 3600, new KeycloakTokenVerifier(false, "", ""));

        Account account = new Account("kc-123", "student@peerlearn.tn", "Yasmine", "hash", Role.STUDENT, true);
        account.setId(42L);

        String token = jwtService.generateToken(account);
        JwtService.JwtClaims claims = jwtService.parseAndValidate(token);

        assertThat(claims.accountId()).isEqualTo(42L);
        assertThat(claims.keycloakId()).isEqualTo("kc-123");
        assertThat(claims.email()).isEqualTo("student@peerlearn.tn");
        assertThat(claims.role()).isEqualTo("STUDENT");
    }

    @Test
    void parseAndValidate_rejectsTamperedToken() throws Exception {
        JwtService jwtService = new JwtService(objectMapper, "test-secret-key-for-unit-tests-2026", 3600, new KeycloakTokenVerifier(false, "", ""));
        Account account = new Account("kc-123", "student@peerlearn.tn", "Yasmine", "hash", Role.STUDENT, true);
        account.setId(42L);

        String token = jwtService.generateToken(account);
        String tampered = token.substring(0, token.length() - 2) + "xx";

        assertThatThrownBy(() -> jwtService.parseAndValidate(tampered))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void parseAndValidate_rejectsExpiredToken() throws Exception {
        JwtService jwtService = new JwtService(objectMapper, "test-secret-key-for-unit-tests-2026", -10, new KeycloakTokenVerifier(false, "", ""));
        Account account = new Account("kc-123", "student@peerlearn.tn", "Yasmine", "hash", Role.TEACHER, true);
        account.setId(7L);

        String token = jwtService.generateToken(account);

        assertThatThrownBy(() -> jwtService.parseAndValidate(token))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("expired");
    }
}
