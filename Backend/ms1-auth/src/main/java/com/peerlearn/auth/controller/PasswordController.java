package com.peerlearn.auth.controller;

import com.peerlearn.auth.dto.ForgotPasswordRequest;
import com.peerlearn.auth.dto.ResetPasswordRequest;
import com.peerlearn.auth.exception.GlobalExceptionHandler;
import com.peerlearn.auth.service.PasswordResetService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth/password")
@Tag(name = "Password", description = "Forgotten password: code sent by email (SMTP)")
public class PasswordController {

    private final PasswordResetService passwordReset;

    public PasswordController(PasswordResetService passwordReset) {
        this.passwordReset = passwordReset;
    }

    @PostMapping("/forgot")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Send a password reset code by email",
            description = "Always answers 202, even when no account uses this email, so that accounts cannot be guessed.")
    @ApiResponse(responseCode = "202", description = "Request accepted")
    @ApiResponse(responseCode = "400", description = "Invalid email",
            content = @Content(schema = @Schema(implementation = GlobalExceptionHandler.ApiError.class)))
    public void forgot(@Valid @RequestBody ForgotPasswordRequest request) {
        passwordReset.request(request.email());
    }

    @PostMapping("/reset")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Choose a new password with the code received by email",
            description = "The code works once, for a limited time, and is refused after 5 wrong tries. The password is changed in MS1 and in Keycloak.")
    @ApiResponse(responseCode = "204", description = "Password changed")
    @ApiResponse(responseCode = "400", description = "Wrong or expired code, or password too short",
            content = @Content(schema = @Schema(implementation = GlobalExceptionHandler.ApiError.class)))
    public void reset(@Valid @RequestBody ResetPasswordRequest request) {
        passwordReset.reset(request.email(), request.code(), request.password());
    }
}
