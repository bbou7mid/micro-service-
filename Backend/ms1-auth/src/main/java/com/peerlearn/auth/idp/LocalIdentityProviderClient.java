package com.peerlearn.auth.idp;

import com.peerlearn.auth.entity.Account;
import com.peerlearn.auth.entity.Role;
import com.peerlearn.auth.exception.InvalidCredentialsException;
import com.peerlearn.auth.security.JwtService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Standalone identity provider implementation used when Keycloak is disabled
 * (auth.keycloak.enabled=false). Generates local UUIDs, verifies BCrypt hashes,
 * and issues signed HS256 JWTs compatible with PeerLearn gateway/service claims.
 */
@Component
@ConditionalOnProperty(name = "auth.keycloak.enabled", havingValue = "false", matchIfMissing = true)
public class LocalIdentityProviderClient implements IdentityProviderClient {

    private static final Logger log = LoggerFactory.getLogger(LocalIdentityProviderClient.class);

    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public LocalIdentityProviderClient(PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Override
    public String createUser(String email, String rawPassword, String fullName, Role role) {
        String localId = UUID.randomUUID().toString();
        log.debug("Local IdP created identity {} for email={} with role={}", localId, email, role);
        return localId;
    }

    @Override
    public AuthTokens authenticate(Account account, String rawPassword) {
        if (account.getPasswordHash() == null || !passwordEncoder.matches(rawPassword, account.getPasswordHash())) {
            throw new InvalidCredentialsException("Invalid email or password");
        }
        String accessToken = jwtService.generateToken(account);
        return new AuthTokens(accessToken, null, "Bearer", jwtService.getExpirationSeconds());
    }

    @Override
    public void updateUserRole(String keycloakId, Role oldRole, Role newRole) {
        log.debug("Local IdP role updated for keycloakId={}: {} -> {}", keycloakId, oldRole, newRole);
    }

    @Override
    public void updateUserStatus(String keycloakId, boolean enabled) {
        log.debug("Local IdP status updated for keycloakId={}: enabled={}", keycloakId, enabled);
    }
}
