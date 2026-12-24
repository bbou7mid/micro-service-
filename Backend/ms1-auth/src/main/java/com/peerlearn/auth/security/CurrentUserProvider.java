package com.peerlearn.auth.security;

public interface CurrentUserProvider {

    Long getUserId();

    String getKeycloakId();

    String getEmail();

    String getRole();

    default boolean isAuthenticated() {
        return getUserId() != null
                || (getKeycloakId() != null && !getKeycloakId().isBlank())
                || (getEmail() != null && !getEmail().isBlank());
    }
}
