package com.peerlearn.analytics.controller;

import com.peerlearn.analytics.dto.*;
import com.peerlearn.analytics.exception.GlobalExceptionHandler;
import com.peerlearn.analytics.security.CurrentUserProvider;
import com.peerlearn.analytics.security.RoleGuard;
import com.peerlearn.analytics.service.AnalyticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/analytics")
@Validated
@Tag(name = "Analytics", description = "Endpoints for student progress, course analytics, tutor rankings, dashboard and weekly reports")
public class AnalyticsController {

    private final AnalyticsService analyticsService;
    private final CurrentUserProvider currentUser;

    public AnalyticsController(AnalyticsService analyticsService, CurrentUserProvider currentUser) {
        this.analyticsService = analyticsService;
        this.currentUser = currentUser;
    }

    @GetMapping("/students/{id}/progress")
    @Operation(
            summary = "Get student learning progress",
            description = "Returns quiz statistics, tutoring sessions attended, forum posts, per-course breakdown, and recent quiz trend for a student. A STUDENT can only see their own progress; TEACHER and ADMIN can see everyone.",
            parameters = {
                    @Parameter(name = "X-User-Role", in = ParameterIn.HEADER, required = true,
                            description = "Caller role", example = "STUDENT",
                            schema = @Schema(type = "string", allowableValues = {"STUDENT", "TEACHER", "ADMIN"})),
                    @Parameter(name = "X-User-Id", in = ParameterIn.HEADER, required = false,
                            description = "Caller user ID", example = "101")
            }
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Student progress retrieved"),
            @ApiResponse(responseCode = "400", description = "Invalid student ID",
                    content = @Content(schema = @Schema(implementation = GlobalExceptionHandler.ApiError.class))),
            @ApiResponse(responseCode = "403", description = "Missing or unknown X-User-Role",
                    content = @Content(schema = @Schema(implementation = GlobalExceptionHandler.ApiError.class))),
            @ApiResponse(responseCode = "404", description = "No analytics data found for this student",
                    content = @Content(schema = @Schema(implementation = GlobalExceptionHandler.ApiError.class)))
    })
    public ResponseEntity<StudentProgressResponse> getStudentProgress(
            @Parameter(description = "Student ID", example = "101")
            @PathVariable @Min(1) Long id) {
        RoleGuard.requireSelfOrStaff(currentUser, id);
        return ResponseEntity.ok(analyticsService.getStudentProgress(id));
    }

    @GetMapping("/courses/{id}")
    @Operation(
            summary = "Get course analytics",
            description = "Returns completed sessions, average quiz score, pass rate, distinct active students, forum posts, and distinct tutors for a course. Requires any authenticated role (STUDENT, TEACHER, ADMIN).",
            parameters = {
                    @Parameter(name = "X-User-Role", in = ParameterIn.HEADER, required = true,
                            description = "Caller role", example = "TEACHER",
                            schema = @Schema(type = "string", allowableValues = {"STUDENT", "TEACHER", "ADMIN"})),
                    @Parameter(name = "X-User-Id", in = ParameterIn.HEADER, required = false,
                            description = "Caller user ID", example = "301")
            }
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Course analytics retrieved"),
            @ApiResponse(responseCode = "400", description = "Invalid course ID",
                    content = @Content(schema = @Schema(implementation = GlobalExceptionHandler.ApiError.class))),
            @ApiResponse(responseCode = "403", description = "Missing or unknown X-User-Role",
                    content = @Content(schema = @Schema(implementation = GlobalExceptionHandler.ApiError.class))),
            @ApiResponse(responseCode = "404", description = "No analytics data found for this course",
                    content = @Content(schema = @Schema(implementation = GlobalExceptionHandler.ApiError.class)))
    })
    public ResponseEntity<CourseAnalyticsResponse> getCourseAnalytics(
            @Parameter(description = "Course ID", example = "1")
            @PathVariable @Min(1) Long id) {
        RoleGuard.requireAuthenticated(currentUser);
        return ResponseEntity.ok(analyticsService.getCourseAnalytics(id));
    }

    @GetMapping("/dashboard")
    @Operation(
            summary = "Get global analytics dashboard",
            description = "Returns global platform totals, sessions per course, and top 3 tutors, and persists/refreshes Indicator snapshots. Restricted to TEACHER and ADMIN.",
            parameters = {
                    @Parameter(name = "X-User-Role", in = ParameterIn.HEADER, required = true,
                            description = "Caller role (TEACHER or ADMIN)", example = "TEACHER",
                            schema = @Schema(type = "string", allowableValues = {"TEACHER", "ADMIN", "STUDENT"})),
                    @Parameter(name = "X-User-Id", in = ParameterIn.HEADER, required = false,
                            description = "Caller user ID", example = "301")
            }
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Dashboard retrieved and indicators refreshed"),
            @ApiResponse(responseCode = "403", description = "Forbidden — requires TEACHER or ADMIN role",
                    content = @Content(schema = @Schema(implementation = GlobalExceptionHandler.ApiError.class)))
    })
    public ResponseEntity<DashboardResponse> getDashboard() {
        RoleGuard.requireRole(currentUser, "TEACHER", "ADMIN");
        return ResponseEntity.ok(analyticsService.getDashboard());
    }

    @GetMapping("/top-tutors")
    @Operation(
            summary = "Get top-ranked tutors",
            description = "Ranks tutors using formula: score = avgRating * 0.7 + (min(sessionsCompleted, 10) / 10 * 5) * 0.3, tie-breaker sessionsCompleted desc. Publicly accessible."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Top tutors list retrieved"),
            @ApiResponse(responseCode = "400", description = "Invalid limit or courseId parameter",
                    content = @Content(schema = @Schema(implementation = GlobalExceptionHandler.ApiError.class)))
    })
    public ResponseEntity<List<TutorRankResponse>> getTopTutors(
            @Parameter(description = "Maximum number of tutors to return (1-50)", example = "5")
            @RequestParam(defaultValue = "5") @Min(1) @Max(50) int limit,
            @Parameter(description = "Optional course ID filter", example = "1")
            @RequestParam(required = false) @Min(1) Long courseId) {
        return ResponseEntity.ok(analyticsService.getTopTutors(limit, courseId));
    }

    @GetMapping("/weekly-report")
    @Operation(
            summary = "Get weekly activity report",
            description = "Returns Monday-to-Sunday activity metrics (sessions by day/course, quizzes, forum posts, best tutor). Restricted to TEACHER and ADMIN.",
            parameters = {
                    @Parameter(name = "X-User-Role", in = ParameterIn.HEADER, required = true,
                            description = "Caller role (TEACHER or ADMIN)", example = "TEACHER",
                            schema = @Schema(type = "string", allowableValues = {"TEACHER", "ADMIN", "STUDENT"})),
                    @Parameter(name = "X-User-Id", in = ParameterIn.HEADER, required = false,
                            description = "Caller user ID", example = "301")
            }
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Weekly report retrieved"),
            @ApiResponse(responseCode = "400", description = "Invalid weekStart date format (expected YYYY-MM-DD)",
                    content = @Content(schema = @Schema(implementation = GlobalExceptionHandler.ApiError.class))),
            @ApiResponse(responseCode = "403", description = "Forbidden — requires TEACHER or ADMIN role",
                    content = @Content(schema = @Schema(implementation = GlobalExceptionHandler.ApiError.class)))
    })
    public ResponseEntity<WeeklyReportResponse> getWeeklyReport(
            @Parameter(description = "Start date of the week (ISO YYYY-MM-DD). Defaults to Monday of current week.", example = "2026-11-30")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate weekStart) {
        RoleGuard.requireRole(currentUser, "TEACHER", "ADMIN");
        return ResponseEntity.ok(analyticsService.getWeeklyReport(weekStart));
    }
}
