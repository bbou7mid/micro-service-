package com.peerlearn.auth.dto;

import com.peerlearn.auth.entity.Role;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "User registration payload")
public record RegisterRequest(
        @Schema(description = "Unique email address", example = "yasmine.benali@esprit.tn")
        @NotBlank(message = "Email is required")
        @Email(message = "Email must be valid")
        @Size(max = 180, message = "Email must be at most 180 characters")
        String email,

        @Schema(description = "Account password (min 6 characters)", example = "secret123")
        @NotBlank(message = "Password is required")
        @Size(min = 6, max = 100, message = "Password must be between 6 and 100 characters")
        String password,

        @Schema(description = "Full name (optional, forwarded in AccountRegistered event)", example = "Yasmine Ben Ali")
        @Size(max = 120, message = "Full name must be at most 120 characters")
        String fullName,

        @Schema(description = "Account role (defaults to STUDENT if omitted)", example = "STUDENT")
        Role role
) {
}
