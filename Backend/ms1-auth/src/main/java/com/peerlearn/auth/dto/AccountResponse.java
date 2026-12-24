package com.peerlearn.auth.dto;

import com.peerlearn.auth.entity.Role;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Public representation of a user account (never exposes password hash)")
public record AccountResponse(
        @Schema(description = "Internal account ID", example = "1")
        Long id,

        @Schema(description = "Keycloak user UUID", example = "550e8400-e29b-41d4-a716-446655440000")
        String keycloakId,

        @Schema(description = "Account email", example = "student1@peerlearn.tn")
        String email,

        @Schema(description = "User full name", example = "Yasmine Ben Ali")
        String fullName,

        @Schema(description = "Assigned role", example = "STUDENT")
        Role role,

        @Schema(description = "Whether the account is active", example = "true")
        boolean enabled,

        @Schema(description = "Account creation timestamp")
        LocalDateTime createdAt,

        @Schema(description = "Last update timestamp")
        LocalDateTime updatedAt
) {
}
