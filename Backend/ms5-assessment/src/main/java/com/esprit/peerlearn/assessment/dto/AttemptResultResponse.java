package com.esprit.peerlearn.assessment.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Individual attempt result")
public record AttemptResultResponse(
    @Schema(description = "Attempt ID", example = "1")
    Long attemptId,

    @Schema(description = "Quiz ID", example = "1")
    Long quizId,

    @Schema(description = "Quiz title", example = "Introduction to Java")
    String quizTitle,

    @Schema(description = "Course ID", example = "1")
    Long courseId,

    @Schema(description = "Score achieved", example = "75.0")
    Double score,

    @Schema(description = "Whether passed", example = "true")
    Boolean passed,

    @Schema(description = "Submission timestamp", example = "2024-01-15T10:15:00")
    LocalDateTime submittedAt
) {}
