package com.peerlearn.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "New password payload")
public record ResetPasswordRequest(
        @Schema(description = "Email address of the account", example = "yasmine.benali@esprit.tn")
        @NotBlank(message = "Email is required")
        @Size(max = 180, message = "Email must be at most 180 characters")
        String email,

        @Schema(description = "8-digit code received by email", example = "1234 5678")
        @NotBlank(message = "Code is required")
        @Size(max = 20, message = "Code is too long")
        String code,

        @Schema(description = "New password (min 6 characters)", example = "nouveau123")
        @NotBlank(message = "Password is required")
        @Size(min = 6, max = 100, message = "Password must be between 6 and 100 characters")
        String password
) {
}
