package com.peerlearn.auth.idp;

/** subject : identifiant de l'utilisateur chez Keycloak (null en mode local). */
public record AuthTokens(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresIn,
        String subject
) {
    public AuthTokens(String accessToken, String refreshToken, String tokenType, long expiresIn) {
        this(accessToken, refreshToken, tokenType, expiresIn, null);
    }
}
