package com.peerlearn.analytics.dto.event;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

@Schema(description = "Event emitted by MS4 Tutoring when a student rates a tutoring session")
public record SessionRatedEvent(
        @Schema(description = "Unique tutoring session ID", example = "1001")
        @NotNull(message = "sessionId is required") Long sessionId,
        @Schema(description = "Tutor user ID", example = "201")
        @NotNull(message = "tutorId is required") Long tutorId,
        @Schema(description = "Rating from 1 to 5", example = "5")
        @NotNull(message = "rating is required")
        @Min(value = 1, message = "rating must be between 1 and 5")
        @Max(value = 5, message = "rating must be between 1 and 5") Integer rating,
        @Schema(description = "Rating timestamp (ISO-8601)", example = "2026-11-30T15:00:00")
        LocalDateTime ratedAt
) {}
