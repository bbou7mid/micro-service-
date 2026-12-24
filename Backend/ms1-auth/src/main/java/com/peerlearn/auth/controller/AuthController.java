package com.peerlearn.auth.controller;

import com.peerlearn.auth.dto.*;
import com.peerlearn.auth.entity.Role;
import com.peerlearn.auth.exception.GlobalExceptionHandler;
import com.peerlearn.auth.security.CurrentUserProvider;
import com.peerlearn.auth.security.RoleGuard;
import com.peerlearn.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/api/auth")
@Validated
@Tag(name = "Auth", description = "Endpoints for registration, login, current user profile, and admin account management")
public class AuthController {

    private final AuthService authService;
    private final CurrentUserProvider currentUser;

    public AuthController(AuthService authService, CurrentUserProvider currentUser) {
        this.authService = authService;
        this.currentUser = currentUser;
    }

    @PostMapping("/register")
    @Operation(
            summary = "Register a new user account",
            description = "Creates an account in MS1 (and Keycloak when enabled) and publishes an AccountRegistered event on RabbitMQ."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Account created"),
            @ApiResponse(responseCode = "400", description = "Invalid input payload",
                    content = @Content(schema = @Schema(implementation = GlobalExceptionHandler.ApiError.class))),
            @ApiResponse(responseCode = "403", description = "ADMIN role requested",
                    content = @Content(schema = @Schema(implementation = GlobalExceptionHandler.ApiError.class))),
            @ApiResponse(responseCode = "409", description = "Email already registered",
                    content = @Content(schema = @Schema(implementation = GlobalExceptionHandler.ApiError.class)))
    })
    public ResponseEntity<AccountResponse> register(@Valid @RequestBody RegisterRequest request) {
        AccountResponse created = authService.register(request);
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/auth/accounts/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PostMapping("/login")
    @Operation(
            summary = "Authenticate user and obtain JWT",
            description = "Validates credentials and returns a JWT access token. Disabled accounts are rejected with 403 Forbidden."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Login successful"),
            @ApiResponse(responseCode = "401", description = "Invalid email or password",
                    content = @Content(schema = @Schema(implementation = GlobalExceptionHandler.ApiError.class))),
            @ApiResponse(responseCode = "403", description = "Account is disabled",
                    content = @Content(schema = @Schema(implementation = GlobalExceptionHandler.ApiError.class)))
    })
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @GetMapping("/me")
    @Operation(
            summary = "Get current authenticated user account",
            description = "Returns the authenticated user's account using the Bearer JWT or Gateway-forwarded X-User-* headers.",
            security = @SecurityRequirement(name = "bearerAuth"),
            parameters = {
                    @Parameter(name = "X-User-Id", in = ParameterIn.HEADER, required = false,
                            description = "Caller account ID (when not using Bearer JWT)", example = "1"),
                    @Parameter(name = "X-User-Email", in = ParameterIn.HEADER, required = false,
                            description = "Caller email (when not using Bearer JWT)", example = "student1@peerlearn.tn"),
                    @Parameter(name = "X-User-Role", in = ParameterIn.HEADER, required = false,
                            description = "Caller role (when not using Bearer JWT)", example = "STUDENT")
            }
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Authenticated account retrieved"),
            @ApiResponse(responseCode = "401", description = "Missing or invalid authentication",
                    content = @Content(schema = @Schema(implementation = GlobalExceptionHandler.ApiError.class)))
    })
    public ResponseEntity<AccountResponse> me() {
        return ResponseEntity.ok(authService.getCurrentAccount(currentUser));
    }

    @GetMapping("/accounts")
    @Operation(
            summary = "List accounts (paginated, optional role filter)",
            description = "Returns paginated accounts filtered optionally by role. Restricted to ADMIN.",
            security = @SecurityRequirement(name = "bearerAuth"),
            parameters = {
                    @Parameter(name = "X-User-Role", in = ParameterIn.HEADER, required = false,
                            description = "Caller role (ADMIN required when not using Bearer JWT)", example = "ADMIN",
                            schema = @Schema(type = "string", allowableValues = {"ADMIN", "TEACHER", "STUDENT"}))
            }
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Accounts retrieved"),
            @ApiResponse(responseCode = "403", description = "Forbidden — ADMIN role required",
                    content = @Content(schema = @Schema(implementation = GlobalExceptionHandler.ApiError.class)))
    })
    public ResponseEntity<PagedAccountsResponse> listAccounts(
            @Parameter(description = "Optional role filter", example = "STUDENT")
            @RequestParam(required = false) Role role,
            @Parameter(description = "Zero-based page index", example = "0")
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @Parameter(description = "Page size (1-100)", example = "10")
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size
    ) {
        RoleGuard.requireRole(currentUser, "ADMIN");
        return ResponseEntity.ok(authService.listAccounts(role, page, size));
    }

    @PutMapping("/accounts/{id}/role")
    @Operation(
            summary = "Update an account's role",
            description = "Assigns a new role (STUDENT, TEACHER, ADMIN) to an account and syncs Keycloak. Restricted to ADMIN.",
            security = @SecurityRequirement(name = "bearerAuth"),
            parameters = {
                    @Parameter(name = "X-User-Role", in = ParameterIn.HEADER, required = false,
                            description = "Caller role (ADMIN required when not using Bearer JWT)", example = "ADMIN",
                            schema = @Schema(type = "string", allowableValues = {"ADMIN", "TEACHER", "STUDENT"}))
            }
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Role updated"),
            @ApiResponse(responseCode = "403", description = "Forbidden — ADMIN role required",
                    content = @Content(schema = @Schema(implementation = GlobalExceptionHandler.ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Account not found",
                    content = @Content(schema = @Schema(implementation = GlobalExceptionHandler.ApiError.class)))
    })
    public ResponseEntity<AccountResponse> updateRole(
            @Parameter(description = "Account ID", example = "3")
            @PathVariable @Min(1) Long id,
            @Valid @RequestBody UpdateRoleRequest request
    ) {
        RoleGuard.requireRole(currentUser, "ADMIN");
        return ResponseEntity.ok(authService.updateRole(id, request.role()));
    }

    @PatchMapping("/accounts/{id}/status")
    @Operation(
            summary = "Enable or disable an account",
            description = "Activates or deactivates an account (disabled accounts are blocked from logging in with 403). Restricted to ADMIN.",
            security = @SecurityRequirement(name = "bearerAuth"),
            parameters = {
                    @Parameter(name = "X-User-Role", in = ParameterIn.HEADER, required = false,
                            description = "Caller role (ADMIN required when not using Bearer JWT)", example = "ADMIN",
                            schema = @Schema(type = "string", allowableValues = {"ADMIN", "TEACHER", "STUDENT"}))
            }
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Status updated"),
            @ApiResponse(responseCode = "403", description = "Forbidden — ADMIN role required",
                    content = @Content(schema = @Schema(implementation = GlobalExceptionHandler.ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Account not found",
                    content = @Content(schema = @Schema(implementation = GlobalExceptionHandler.ApiError.class)))
    })
    public ResponseEntity<AccountResponse> updateStatus(
            @Parameter(description = "Account ID", example = "3")
            @PathVariable @Min(1) Long id,
            @Valid @RequestBody UpdateStatusRequest request
    ) {
        RoleGuard.requireRole(currentUser, "ADMIN");
        return ResponseEntity.ok(authService.updateStatus(id, request.enabled()));
    }
}
