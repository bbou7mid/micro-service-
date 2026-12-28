package com.peerlearn.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Forgotten password payload")
public record ForgotPasswordRequest(
        @Schema(description = "Email address of the account", example = "yasmine.benali@esprit.tn")
        @NotBlank(message = "Email is required")
        @Email(message = "Email must be valid")
        @Size(max = 180, message = "Email must be at most 180 characters")
        String email
) {
}
