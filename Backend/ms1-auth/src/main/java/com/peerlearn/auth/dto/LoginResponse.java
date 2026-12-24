package com.peerlearn.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Authentication response containing JWT tokens and account details")
public record LoginResponse(
        @Schema(description = "JWT access token")
        String accessToken,

        @Schema(description = "Refresh token (present in Keycloak mode)")
        String refreshToken,

        @Schema(description = "Token type", example = "Bearer")
        String tokenType,

        @Schema(description = "Access token lifetime in seconds", example = "3600")
        long expiresIn,

        @Schema(description = "Authenticated account details")
        AccountResponse account
) {
}
