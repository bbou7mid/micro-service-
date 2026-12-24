package com.esprit.peerlearn.assessment.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Attempt result")
public record AttemptResponse(
    @Schema(description = "Attempt ID", example = "1")
    Long attemptId,

    @Schema(description = "Quiz ID", example = "1")
    Long quizId,

    @Schema(description = "Student ID", example = "42")
    Long studentId,

    @Schema(description = "Score (0-100)", example = "75.0")
    Double score,

    @Schema(description = "Whether the attempt passed", example = "true")
    Boolean passed,

    @Schema(description = "Number of correct answers", example = "3")
    Integer correctAnswers,

    @Schema(description = "Total number of questions", example = "4")
    Integer totalQuestions,

    @Schema(description = "Submission timestamp", example = "2024-01-15T10:15:00")
    LocalDateTime submittedAt
) {}
