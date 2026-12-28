package com.peerlearn.auth.idp;

import com.peerlearn.auth.config.KeycloakProperties;
import com.peerlearn.auth.entity.Account;
import com.peerlearn.auth.entity.Role;
import com.peerlearn.auth.exception.IdentityProviderException;
import com.peerlearn.auth.exception.ConflictException;
import com.peerlearn.auth.exception.InvalidCredentialsException;
import com.peerlearn.auth.security.JwtService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Keycloak REST/OIDC client used when {@code auth.keycloak.enabled=true}.
 * Uses Keycloak Admin REST API for user provisioning, role assignment and enable/disable,
 * and the OpenID Connect token endpoint for password-grant authentication.
 */
@Component
@ConditionalOnProperty(name = "auth.keycloak.enabled", havingValue = "true")
public class KeycloakIdentityProviderClient implements IdentityProviderClient {

    private static final Logger log = LoggerFactory.getLogger(KeycloakIdentityProviderClient.class);

    private final KeycloakProperties props;
    private final RestClient restClient;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public KeycloakIdentityProviderClient(KeycloakProperties props, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.props = props;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.restClient = RestClient.builder()
                .baseUrl(props.getServerUrl())
                .build();
    }

    @Override
    public String createUser(String email, String rawPassword, String fullName, Role role) {
        String adminToken = fetchAdminToken();

        Map<String, Object> userPayload = new LinkedHashMap<>();
        userPayload.put("username", email);
        userPayload.put("email", email);
        userPayload.put("enabled", true);
        userPayload.put("emailVerified", true);
        if (fullName != null && !fullName.isBlank()) {
            String[] parts = fullName.trim().split("\\s+", 2);
            userPayload.put("firstName", parts[0]);
            if (parts.length > 1) {
                userPayload.put("lastName", parts[1]);
            }
        }
        userPayload.put("credentials", List.of(Map.of(
                "type", "password",
                "value", rawPassword,
                "temporary", false
        )));

        try {
            ResponseEntity<Void> response = restClient.post()
                    .uri("/admin/realms/{realm}/users", props.getRealm())
                    .header("Authorization", "Bearer " + adminToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(userPayload)
                    .retrieve()
                    .toBodilessEntity();

            URI location = response.getHeaders().getLocation();
            if (location == null) {
                throw new IdentityProviderException("Keycloak did not return a Location header for created user");
            }
            String path = location.getPath();
            String keycloakId = path.substring(path.lastIndexOf('/') + 1);

            try {
                assignRealmRole(adminToken, keycloakId, role);
            } catch (RuntimeException e) {
                deleteUser(keycloakId);
                throw e;
            }
            log.info("Keycloak user created: email={}, keycloakId={}, role={}", email, keycloakId, role);
            return keycloakId;
        } catch (HttpClientErrorException.Conflict e) {
            throw new ConflictException("A Keycloak user with email '" + email + "' already exists");
        } catch (IdentityProviderException e) {
            throw e;
        } catch (Exception e) {
            throw new IdentityProviderException("Failed to create user in Keycloak: " + e.getMessage(), e);
        }
    }

    /**
     * Ouvre une session Keycloak. Un compte cree avant l'activation de Keycloak (ou le compte de demonstration)
     * n'y existe pas encore : il y est ajoute a sa premiere connexion, si son mot de passe est correct.
     */
    @Override
    public AuthTokens authenticate(Account account, String rawPassword) {
        AuthTokens tokens;
        try {
            tokens = requestTokens(account, rawPassword);
        } catch (InvalidCredentialsException e) {
            if (!addMissingUser(account, rawPassword)) {
                throw e;
            }
            tokens = requestTokens(account, rawPassword);
        }
        JwtService.JwtClaims claims = jwtService.parseAndValidate(tokens.accessToken());
        if (!account.getId().equals(claims.accountId())) {
            // base MS1 recreee alors que Keycloak a garde l'utilisateur
            linkAccount(claims.keycloakId(), account.getId());
            tokens = requestTokens(account, rawPassword);
        }
        return new AuthTokens(tokens.accessToken(), tokens.refreshToken(), tokens.tokenType(),
                tokens.expiresIn(), claims.keycloakId());
    }

    private boolean addMissingUser(Account account, String rawPassword) {
        if (account.getPasswordHash() == null || !passwordEncoder.matches(rawPassword, account.getPasswordHash())
                || findUserId(account.getEmail()) != null) {
            return false;
        }
        String keycloakId = createUser(account.getEmail(), rawPassword, account.getFullName(), account.getRole());
        linkAccount(keycloakId, account.getId());
        return true;
    }

    /** Change le mot de passe et ferme les sessions deja ouvertes chez Keycloak. */
    @Override
    public void resetPassword(String email, String newPassword) {
        String keycloakId = findUserId(email);
        if (keycloakId == null) {
            // compte jamais connecte : il sera cree dans Keycloak a sa premiere connexion, avec le mot de passe de MS1
            return;
        }
        try {
            String adminToken = fetchAdminToken();
            restClient.put()
                    .uri("/admin/realms/{realm}/users/{id}/reset-password", props.getRealm(), keycloakId)
                    .header("Authorization", "Bearer " + adminToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("type", "password", "value", newPassword, "temporary", false))
                    .retrieve()
                    .toBodilessEntity();
            closeSessions(adminToken, keycloakId);
        } catch (IdentityProviderException e) {
            throw e;
        } catch (Exception e) {
            throw new IdentityProviderException("Failed to change the password in Keycloak: " + e.getMessage(), e);
        }
    }

    /** Le mot de passe est deja change : un echec ici ne doit pas annuler l'operation. */
    private void closeSessions(String adminToken, String keycloakId) {
        try {
            restClient.post()
                    .uri("/admin/realms/{realm}/users/{id}/logout", props.getRealm(), keycloakId)
                    .header("Authorization", "Bearer " + adminToken)
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception e) {
            log.warn("Keycloak sessions of user {} could not be closed: {}", keycloakId, e.getMessage());
        }
    }

    private String findUserId(String email) {
        try {
            List<Map<String, Object>> found = restClient.get()
                    .uri("/admin/realms/{realm}/users?username={email}&exact=true", props.getRealm(), email)
                    .header("Authorization", "Bearer " + fetchAdminToken())
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            return found == null || found.isEmpty() ? null : String.valueOf(found.get(0).get("id"));
        } catch (IdentityProviderException e) {
            throw e;
        } catch (Exception e) {
            throw new IdentityProviderException("Failed to search user in Keycloak: " + e.getMessage(), e);
        }
    }

    private AuthTokens requestTokens(Account account, String rawPassword) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "password");
        form.add("client_id", props.getClientId());
        if (props.getClientSecret() != null && !props.getClientSecret().isBlank()) {
            form.add("client_secret", props.getClientSecret());
        }
        form.add("username", account.getEmail());
        form.add("password", rawPassword);

        try {
            Map<String, Object> body = restClient.post()
                    .uri("/realms/{realm}/protocol/openid-connect/token", props.getRealm())
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});

            if (body == null || !body.containsKey("access_token")) {
                throw new IdentityProviderException("Keycloak token response missing access_token");
            }
            String accessToken = String.valueOf(body.get("access_token"));
            String refreshToken = body.get("refresh_token") != null ? String.valueOf(body.get("refresh_token")) : null;
            String tokenType = body.get("token_type") != null ? String.valueOf(body.get("token_type")) : "Bearer";
            long expiresIn = body.get("expires_in") instanceof Number n ? n.longValue() : 300L;

            return new AuthTokens(accessToken, refreshToken, tokenType, expiresIn);
        } catch (HttpClientErrorException.Unauthorized | HttpClientErrorException.BadRequest e) {
            throw new InvalidCredentialsException("Invalid email or password");
        } catch (IdentityProviderException e) {
            throw e;
        } catch (Exception e) {
            throw new IdentityProviderException("Keycloak authentication failed: " + e.getMessage(), e);
        }
    }

    @Override
    public void updateUserRole(String keycloakId, Role oldRole, Role newRole) {
        String adminToken = fetchAdminToken();
        try {
            if (oldRole != null && oldRole != newRole) {
                Map<String, Object> oldRoleRep = fetchRealmRole(adminToken, oldRole);
                restClient.method(org.springframework.http.HttpMethod.DELETE)
                        .uri("/admin/realms/{realm}/users/{id}/role-mappings/realm", props.getRealm(), keycloakId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(List.of(oldRoleRep))
                        .retrieve()
                        .toBodilessEntity();
            }
            assignRealmRole(adminToken, keycloakId, newRole);
        } catch (HttpClientErrorException.NotFound e) {
            log.info("Keycloak user {} does not exist yet, role will be set at first login", keycloakId);
        } catch (Exception e) {
            throw new IdentityProviderException("Failed to update user role in Keycloak: " + e.getMessage(), e);
        }
    }

    @Override
    public void updateUserStatus(String keycloakId, boolean enabled) {
        updateUser(keycloakId, user -> user.put("enabled", enabled));
    }

    @Override
    public void linkAccount(String keycloakId, Long accountId) {
        updateUser(keycloakId, user -> {
            Map<String, Object> attributes = new LinkedHashMap<>();
            if (user.get("attributes") instanceof Map<?, ?> current) {
                current.forEach((k, v) -> attributes.put(String.valueOf(k), v));
            }
            attributes.put("accountId", List.of(String.valueOf(accountId)));
            user.put("attributes", attributes);
        });
    }

    @Override
    public void deleteUser(String keycloakId) {
        try {
            restClient.delete()
                    .uri("/admin/realms/{realm}/users/{id}", props.getRealm(), keycloakId)
                    .header("Authorization", "Bearer " + fetchAdminToken())
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception e) {
            log.error("Keycloak user {} could not be removed after a failed registration", keycloakId, e);
        }
    }

    /** Lit l'utilisateur complet, le modifie puis le renvoie : un envoi partiel effacerait ses attributs. */
    private void updateUser(String keycloakId, Consumer<Map<String, Object>> change) {
        String adminToken = fetchAdminToken();
        try {
            Map<String, Object> user = restClient.get()
                    .uri("/admin/realms/{realm}/users/{id}", props.getRealm(), keycloakId)
                    .header("Authorization", "Bearer " + adminToken)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            change.accept(user);
            restClient.put()
                    .uri("/admin/realms/{realm}/users/{id}", props.getRealm(), keycloakId)
                    .header("Authorization", "Bearer " + adminToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(user)
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException.NotFound e) {
            // compte jamais connecte depuis l'activation de Keycloak : il sera cree avec les valeurs de MS1
            log.info("Keycloak user {} does not exist yet", keycloakId);
        } catch (Exception e) {
            throw new IdentityProviderException("Failed to update user in Keycloak: " + e.getMessage(), e);
        }
    }

    private String fetchAdminToken() {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "password");
        form.add("client_id", props.getAdminClientId());
        form.add("username", props.getAdminUsername());
        form.add("password", props.getAdminPassword());

        try {
            Map<String, Object> body = restClient.post()
                    .uri("/realms/{realm}/protocol/openid-connect/token", props.getAdminRealm())
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            if (body == null || !body.containsKey("access_token")) {
                throw new IdentityProviderException("Failed to obtain Keycloak admin access token");
            }
            return String.valueOf(body.get("access_token"));
        } catch (IdentityProviderException e) {
            throw e;
        } catch (Exception e) {
            throw new IdentityProviderException("Failed to authenticate Keycloak admin client: " + e.getMessage(), e);
        }
    }

    private Map<String, Object> fetchRealmRole(String adminToken, Role role) {
        return restClient.get()
                .uri("/admin/realms/{realm}/roles/{roleName}", props.getRealm(), role.name())
                .header("Authorization", "Bearer " + adminToken)
                .retrieve()
                .body(new ParameterizedTypeReference<>() {});
    }

    private void assignRealmRole(String adminToken, String keycloakId, Role role) {
        Map<String, Object> roleRep = fetchRealmRole(adminToken, role);
        restClient.post()
                .uri("/admin/realms/{realm}/users/{id}/role-mappings/realm", props.getRealm(), keycloakId)
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .body(List.of(roleRep))
                .retrieve()
                .toBodilessEntity();
    }
}
