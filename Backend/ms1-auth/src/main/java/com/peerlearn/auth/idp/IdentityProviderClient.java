package com.peerlearn.auth.idp;

import com.peerlearn.auth.entity.Account;
import com.peerlearn.auth.entity.Role;

/**
 * Abstraction over the identity provider (local BCrypt/JWT in standalone dev mode,
 * or Keycloak Admin + OIDC endpoints when auth.keycloak.enabled=true).
 */
public interface IdentityProviderClient {

    /**
     * Registers a user in the identity provider and returns its external/keycloak UUID.
     */
    String createUser(String email, String rawPassword, String fullName, Role role);

    /**
     * Authenticates a user and returns JWT tokens.
     */
    AuthTokens authenticate(Account account, String rawPassword);

    /**
     * Synchronizes role change in the identity provider.
     */
    void updateUserRole(String keycloakId, Role oldRole, Role newRole);

    /**
     * Synchronizes account enabled/disabled status in the identity provider.
     */
    void updateUserStatus(String keycloakId, boolean enabled);

    /**
     * Replaces the password in the identity provider. In local mode MS1 only uses its own hash.
     */
    default void resetPassword(String email, String newPassword) {
    }

    /**
     * Stores the MS1 account id on the identity provider user, so that tokens carry the accountId claim.
     */
    default void linkAccount(String keycloakId, Long accountId) {
    }

    /**
     * Removes a user created in the identity provider when the registration fails afterwards.
     */
    default void deleteUser(String keycloakId) {
    }
}
