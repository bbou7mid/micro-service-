package com.peerlearn.analytics.controller;

import com.peerlearn.analytics.config.SecurityConfig;
import com.peerlearn.analytics.dto.*;
import com.peerlearn.analytics.exception.ResourceNotFoundException;
import com.peerlearn.analytics.service.AnalyticsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AnalyticsController.class)
@Import(SecurityConfig.class)
class AnalyticsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AnalyticsService analyticsService;

    @Test
    void getStudentProgress_returns200ForStudentRole() throws Exception {
        var resp = new StudentProgressResponse(
                101L, 3L, 80.0, 100.0, 2L, 90L, 1L,
                List.of(), new StudentProgressResponse.TrendInfo(80.0, null, "INSUFFICIENT_DATA")
        );
        when(analyticsService.getStudentProgress(101L)).thenReturn(resp);

        mockMvc.perform(get("/api/analytics/students/101/progress")
                        .header("X-User-Role", "STUDENT").header("X-User-Id", "101"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentId").value(101L))
                .andExpect(jsonPath("$.averageScore").value(80.0));
    }

    @Test
    void getStudentProgress_returns404WhenNotFound() throws Exception {
        when(analyticsService.getStudentProgress(999L))
                .thenThrow(new ResourceNotFoundException("No analytics data found for student id=999"));

        mockMvc.perform(get("/api/analytics/students/999/progress")
                        .header("X-User-Role", "STUDENT").header("X-User-Id", "999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void getStudentProgress_ofAnotherStudent_isForbidden_exceptForTeacher() throws Exception {
        mockMvc.perform(get("/api/analytics/students/101/progress")
                        .header("X-User-Role", "STUDENT").header("X-User-Id", "102"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/analytics/students/101/progress")
                        .header("X-User-Role", "TEACHER").header("X-User-Id", "2"))
                .andExpect(status().isOk());
    }

    @Test
    void getStudentProgress_returns403WhenNoRoleHeader() throws Exception {
        mockMvc.perform(get("/api/analytics/students/101/progress"))
                .andExpect(status().isForbidden());
    }

    @Test
    void getCourseAnalytics_returns200And404() throws Exception {
        when(analyticsService.getCourseAnalytics(1L))
                .thenReturn(new CourseAnalyticsResponse(1L, 5L, 78.5, 80.0, 4L, 3L, 2L));
        when(analyticsService.getCourseAnalytics(999L))
                .thenThrow(new ResourceNotFoundException("Not found"));

        mockMvc.perform(get("/api/analytics/courses/1").header("X-User-Role", "TEACHER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.courseId").value(1L));

        mockMvc.perform(get("/api/analytics/courses/999").header("X-User-Role", "TEACHER"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getDashboard_enforcesTeacherOrAdminRole() throws Exception {
        var dash = new DashboardResponse(10L, 3L, 8L, 75.0, 80.0, 5L, List.of(), List.of());
        when(analyticsService.getDashboard()).thenReturn(dash);

        // Missing header -> 403
        mockMvc.perform(get("/api/analytics/dashboard"))
                .andExpect(status().isForbidden());

        // Unknown role -> 403
        mockMvc.perform(get("/api/analytics/dashboard").header("X-User-Role", "GUEST"))
                .andExpect(status().isForbidden());

        // STUDENT -> 403
        mockMvc.perform(get("/api/analytics/dashboard").header("X-User-Role", "STUDENT"))
                .andExpect(status().isForbidden());

        // TEACHER -> 200
        mockMvc.perform(get("/api/analytics/dashboard").header("X-User-Role", "TEACHER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalSessionsCompleted").value(10));

        // ADMIN -> 200
        mockMvc.perform(get("/api/analytics/dashboard").header("X-User-Role", "ADMIN"))
                .andExpect(status().isOk());
    }

    @Test
    void getTopTutors_public200AndValidatesLimit400() throws Exception {
        when(analyticsService.getTopTutors(5, null))
                .thenReturn(List.of(new TutorRankResponse(201L, 10L, 4.9, 9L, 4.93, 1)));

        mockMvc.perform(get("/api/analytics/top-tutors"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].tutorId").value(201L));

        mockMvc.perform(get("/api/analytics/top-tutors").param("limit", "100"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getWeeklyReport_enforcesRoleAndValidatesDate() throws Exception {
        var report = new WeeklyReportResponse(
                LocalDate.of(2026, 11, 23), LocalDate.of(2026, 11, 29),
                3L, Map.of("MONDAY", 3L), List.of(), 2L, 80.0, 100.0, 1L, null
        );
        when(analyticsService.getWeeklyReport(any())).thenReturn(report);

        // STUDENT -> 403
        mockMvc.perform(get("/api/analytics/weekly-report").header("X-User-Role", "STUDENT"))
                .andExpect(status().isForbidden());

        // TEACHER -> 200
        mockMvc.perform(get("/api/analytics/weekly-report")
                        .header("X-User-Role", "TEACHER")
                        .param("weekStart", "2026-11-23"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionsCompleted").value(3));

        // Invalid date -> 400
        mockMvc.perform(get("/api/analytics/weekly-report")
                        .header("X-User-Role", "TEACHER")
                        .param("weekStart", "not-a-date"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getDashboard_acceptsBearerJwtFromMs1Auth() throws Exception {
        var dash = new DashboardResponse(10L, 3L, 8L, 75.0, 80.0, 5L, List.of(), List.of());
        when(analyticsService.getDashboard()).thenReturn(dash);

        String secret = "peerlearn-dev-secret-key-change-in-production-2026-mt41";
        var encoder = java.util.Base64.getUrlEncoder().withoutPadding();
        String header = encoder.encodeToString("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        long exp = java.time.Instant.now().getEpochSecond() + 3600;
        String payload = encoder.encodeToString(("{\"sub\":\"kc-1\",\"accountId\":2,\"role\":\"TEACHER\",\"exp\":" + exp + "}")
                .getBytes(java.nio.charset.StandardCharsets.UTF_8));
        String signingInput = header + "." + payload;
        var mac = javax.crypto.Mac.getInstance("HmacSHA256");
        mac.init(new javax.crypto.spec.SecretKeySpec(secret.getBytes(java.nio.charset.StandardCharsets.UTF_8), "HmacSHA256"));
        String sig = encoder.encodeToString(mac.doFinal(signingInput.getBytes(java.nio.charset.StandardCharsets.UTF_8)));

        mockMvc.perform(get("/api/analytics/dashboard")
                        .header("Authorization", "Bearer " + signingInput + "." + sig))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalSessionsCompleted").value(10));
    }
}
