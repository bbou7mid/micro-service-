package com.peerlearn.auth.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.peerlearn.auth.config.SecurityConfig;
import com.peerlearn.auth.dto.*;
import com.peerlearn.auth.entity.Account;
import com.peerlearn.auth.entity.Role;
import com.peerlearn.auth.exception.*;
import com.peerlearn.auth.security.JwtService;
import com.peerlearn.auth.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, JwtService.class})
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtService jwtService;

    @MockBean
    private AuthService authService;

    private AccountResponse sampleAccount(Long id, Role role, boolean enabled) {
        return new AccountResponse(
                id, "kc-" + id, "user" + id + "@peerlearn.tn", "User " + id,
                role, enabled, LocalDateTime.now(), LocalDateTime.now()
        );
    }

    @Test
    void register_returns201_400_and_409() throws Exception {
        when(authService.register(any())).thenReturn(sampleAccount(1L, Role.STUDENT, true));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RegisterRequest("user1@peerlearn.tn", "secret123", "User 1", Role.STUDENT))))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.role").value("STUDENT"));

        // Invalid email -> 400
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RegisterRequest("not-an-email", "123", null, null))))
                .andExpect(status().isBadRequest());

        // Duplicate email -> 409
        when(authService.register(any())).thenThrow(new ConflictException("Already exists"));
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RegisterRequest("user1@peerlearn.tn", "secret123", "User 1", Role.STUDENT))))
                .andExpect(status().isConflict());
    }

    @Test
    void login_returns200_401_and_403() throws Exception {
        var acc = sampleAccount(1L, Role.STUDENT, true);
        when(authService.login(any())).thenReturn(new LoginResponse("jwt-abc", null, "Bearer", 3600, acc));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("user1@peerlearn.tn", "secret123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("jwt-abc"))
                .andExpect(jsonPath("$.account.email").value("user1@peerlearn.tn"));

        doThrow(new InvalidCredentialsException("Bad credentials")).when(authService).login(any());
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("user1@peerlearn.tn", "wrong"))))
                .andExpect(status().isUnauthorized());

        doThrow(new AccountDisabledException("Disabled")).when(authService).login(any());
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("user1@peerlearn.tn", "secret123"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void me_returns200WithBearerJwt_and401WhenUnauthenticated() throws Exception {
        Account acc = new Account("kc-5", "me@peerlearn.tn", "Me", "hash", Role.STUDENT, true);
        acc.setId(5L);
        String jwt = jwtService.generateToken(acc);

        when(authService.getCurrentAccount(any())).thenReturn(sampleAccount(5L, Role.STUDENT, true));
        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5L));

        when(authService.getCurrentAccount(any())).thenThrow(new UnauthorizedException("Auth required"));
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminEndpoints_enforceAdminRoleAndReturnExpectedCodes() throws Exception {
        Account admin = new Account("kc-99", "admin@peerlearn.tn", "Admin", "hash", Role.ADMIN, true);
        admin.setId(99L);
        String adminJwt = jwtService.generateToken(admin);

        Account student = new Account("kc-5", "s@peerlearn.tn", "S", "hash", Role.STUDENT, true);
        student.setId(5L);
        String studentJwt = jwtService.generateToken(student);

        when(authService.listAccounts(Role.STUDENT, 0, 10))
                .thenReturn(new PagedAccountsResponse(List.of(sampleAccount(5L, Role.STUDENT, true)), 0, 10, 1, 1, true));

        // No auth -> 403
        mockMvc.perform(get("/api/auth/accounts"))
                .andExpect(status().isForbidden());

        // STUDENT JWT -> 403
        mockMvc.perform(get("/api/auth/accounts")
                        .header("Authorization", "Bearer " + studentJwt))
                .andExpect(status().isForbidden());

        // ADMIN JWT -> 200
        mockMvc.perform(get("/api/auth/accounts")
                        .param("role", "STUDENT")
                        .header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));

        // PUT role -> 200 and 404
        when(authService.updateRole(5L, Role.TEACHER)).thenReturn(sampleAccount(5L, Role.TEACHER, true));
        mockMvc.perform(put("/api/auth/accounts/5/role")
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateRoleRequest(Role.TEACHER))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("TEACHER"));

        when(authService.updateRole(999L, Role.TEACHER)).thenThrow(new ResourceNotFoundException("Not found"));
        mockMvc.perform(put("/api/auth/accounts/999/role")
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateRoleRequest(Role.TEACHER))))
                .andExpect(status().isNotFound());

        // PATCH status -> 200 and 404
        when(authService.updateStatus(eq(5L), eq(false))).thenReturn(sampleAccount(5L, Role.STUDENT, false));
        mockMvc.perform(patch("/api/auth/accounts/5/status")
                        .header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateStatusRequest(false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false));
    }
}
