package com.peerlearn.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.peerlearn.auth.dto.*;
import com.peerlearn.auth.entity.Role;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "auth.seed.enabled=true"
})
class AuthIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void fullAuthLifecycle_registerLoginMeRoleAndDisable() throws Exception {
        // 1. Seeded admin can log in and receive a real JWT
        MvcResult adminLoginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest("admin@peerlearn.tn", "admin123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.account.role").value("ADMIN"))
                .andReturn();

        String adminJwt = objectMapper.readTree(adminLoginResult.getResponse().getContentAsString())
                .get("accessToken").asText();

        // 2. Register a new student
        MvcResult registerResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RegisterRequest("integration.user@esprit.tn", "pass1234", "Integration User", null))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andExpect(jsonPath("$.enabled").value(true))
                .andReturn();

        long createdId = objectMapper.readTree(registerResult.getResponse().getContentAsString())
                .get("id").asLong();

        // 3. Duplicate registration -> 409 Conflict
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RegisterRequest("integration.user@esprit.tn", "pass1234", "Dup", null))))
                .andExpect(status().isConflict());

        // 4. Login as newly registered student -> 200 + JWT
        MvcResult userLoginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest("integration.user@esprit.tn", "pass1234"))))
                .andExpect(status().isOk())
                .andReturn();

        String userJwt = objectMapper.readTree(userLoginResult.getResponse().getContentAsString())
                .get("accessToken").asText();

        // 5. GET /api/auth/me with Bearer JWT -> 200
        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + userJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(createdId))
                .andExpect(jsonPath("$.email").value("integration.user@esprit.tn"));

        // 6. Admin lists accounts filtered by STUDENT -> 200
        MvcResult listResult = mockMvc.perform(get("/api/auth/accounts")
                        .param("role", "STUDENT")
                        .header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode listJson = objectMapper.readTree(listResult.getResponse().getContentAsString());
        assertThat(listJson.get("totalElements").asLong()).isGreaterThanOrEqualTo(3);

        // 7. Admin promotes user to TEACHER -> 200
        mockMvc.perform(put("/api/auth/accounts/" + createdId + "/role")
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateRoleRequest(Role.TEACHER))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("TEACHER"));

        // 8. Admin disables user -> 200, then login is rejected with 403 Forbidden
        mockMvc.perform(patch("/api/auth/accounts/" + createdId + "/status")
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateStatusRequest(false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest("integration.user@esprit.tn", "pass1234"))))
                .andExpect(status().isForbidden());
    }
}
