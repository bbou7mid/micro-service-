package com.peerlearn.analytics.dto.event;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;

@Schema(description = "Event emitted by MS5 Assessment when a student submits a quiz attempt")
public record QuizSubmittedEvent(
        @Schema(description = "Unique quiz attempt ID", example = "5001")
        @NotNull(message = "attemptId is required") Long attemptId,
        @Schema(description = "Quiz ID", example = "10")
        @NotNull(message = "quizId is required") Long quizId,
        @Schema(description = "Student user ID", example = "101")
        @NotNull(message = "studentId is required") Long studentId,
        @Schema(description = "Course ID", example = "1")
        @NotNull(message = "courseId is required") Long courseId,
        @Schema(description = "Quiz score (0-100)", example = "85.5")
        @DecimalMin(value = "0.0", message = "score must be between 0 and 100")
        @DecimalMax(value = "100.0", message = "score must be between 0 and 100")
        double score,
        @Schema(description = "Whether the student passed (>= 50%)", example = "true")
        @NotNull(message = "passed is required") Boolean passed,
        @Schema(description = "Submission timestamp (ISO-8601)", example = "2026-11-30T16:15:00")
        @NotNull(message = "submittedAt is required")
        LocalDateTime submittedAt
) {}
