package com.peerlearn.auth.idp;

import com.peerlearn.auth.config.KeycloakProperties;
import com.peerlearn.auth.entity.Account;
import com.peerlearn.auth.entity.Role;
import com.peerlearn.auth.exception.IdentityProviderException;
import com.peerlearn.auth.exception.InvalidCredentialsException;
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
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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

    public KeycloakIdentityProviderClient(KeycloakProperties props) {
        this.props = props;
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

            assignRealmRole(adminToken, keycloakId, role);
            log.info("Keycloak user created: email={}, keycloakId={}, role={}", email, keycloakId, role);
            return keycloakId;
        } catch (IdentityProviderException e) {
            throw e;
        } catch (Exception e) {
            throw new IdentityProviderException("Failed to create user in Keycloak: " + e.getMessage(), e);
        }
    }

    @Override
    public AuthTokens authenticate(Account account, String rawPassword) {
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
        } catch (Exception e) {
            throw new IdentityProviderException("Failed to update user role in Keycloak: " + e.getMessage(), e);
        }
    }

    @Override
    public void updateUserStatus(String keycloakId, boolean enabled) {
        String adminToken = fetchAdminToken();
        try {
            restClient.put()
                    .uri("/admin/realms/{realm}/users/{id}", props.getRealm(), keycloakId)
                    .header("Authorization", "Bearer " + adminToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("enabled", enabled))
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception e) {
            throw new IdentityProviderException("Failed to update user status in Keycloak: " + e.getMessage(), e);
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
