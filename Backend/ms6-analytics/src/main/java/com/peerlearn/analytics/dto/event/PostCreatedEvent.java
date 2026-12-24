package com.peerlearn.analytics.dto.event;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

@Schema(description = "Event emitted by MS7 Forum-Chat when a post/question is created")
public record PostCreatedEvent(
        @Schema(description = "Unique post ID (MongoDB ObjectId string)", example = "674a1b2c3d4e5f0001a2b3c4")
        @NotBlank(message = "postId is required") String postId,
        @Schema(description = "Author user ID", example = "101")
        @NotNull(message = "authorId is required") Long authorId,
        @Schema(description = "Course ID", example = "1")
        @NotNull(message = "courseId is required") Long courseId,
        @Schema(description = "Creation timestamp (ISO-8601)", example = "2026-11-30T17:00:00")
        @NotNull(message = "createdAt is required")
        LocalDateTime createdAt
) {}
