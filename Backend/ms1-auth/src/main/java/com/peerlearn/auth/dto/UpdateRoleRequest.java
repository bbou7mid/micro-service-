package com.peerlearn.auth.dto;

import com.peerlearn.auth.entity.Role;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Payload to update an account's role")
public record UpdateRoleRequest(
        @Schema(description = "New role to assign", example = "TEACHER")
        @NotNull(message = "Role is required")
        Role role
) {
}
