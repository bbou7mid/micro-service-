package com.peerlearn.analytics.dto.event;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

@Schema(description = "Event emitted by MS4 Tutoring when a tutoring session is completed")
public record SessionCompletedEvent(
        @Schema(description = "Unique tutoring session ID", example = "1001")
        @NotNull(message = "sessionId is required") Long sessionId,
        @Schema(description = "Tutor user ID", example = "201")
        @NotNull(message = "tutorId is required") Long tutorId,
        @Schema(description = "Student user ID", example = "101")
        @NotNull(message = "studentId is required") Long studentId,
        @Schema(description = "Course ID", example = "1")
        @NotNull(message = "courseId is required") Long courseId,
        @Schema(description = "Session duration in minutes", example = "60")
        @NotNull(message = "durationMin is required")
        @Min(value = 1, message = "durationMin must be >= 1") Integer durationMin,
        @Schema(description = "Completion timestamp (ISO-8601)", example = "2026-11-30T14:30:00")
        @NotNull(message = "completedAt is required")
        LocalDateTime completedAt
) {}
