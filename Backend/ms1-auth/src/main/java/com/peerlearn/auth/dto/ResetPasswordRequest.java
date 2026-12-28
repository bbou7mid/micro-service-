package com.peerlearn.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "New password payload")
public record ResetPasswordRequest(
        @Schema(description = "Token received by email")
        @NotBlank(message = "Token is required")
        @Size(max = 100, message = "Token is too long")
        String token,

        @Schema(description = "New password (min 6 characters)", example = "nouveau123")
        @NotBlank(message = "Password is required")
        @Size(min = 6, max = 100, message = "Password must be between 6 and 100 characters")
        String password
) {
}
