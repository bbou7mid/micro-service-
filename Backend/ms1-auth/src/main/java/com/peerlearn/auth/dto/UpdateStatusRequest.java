package com.peerlearn.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Payload to enable or disable an account")
public record UpdateStatusRequest(
        @Schema(description = "Whether the account is enabled", example = "false")
        @NotNull(message = "Enabled status is required")
        Boolean enabled
) {
}
