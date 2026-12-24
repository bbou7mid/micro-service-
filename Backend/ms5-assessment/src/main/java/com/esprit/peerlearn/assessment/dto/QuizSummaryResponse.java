package com.esprit.peerlearn.assessment.dto;

import com.esprit.peerlearn.assessment.entity.Difficulty;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Quiz summary for listing")
public record QuizSummaryResponse(
    @Schema(description = "Quiz ID", example = "1")
    Long id,

    @Schema(description = "Course ID", example = "1")
    Long courseId,

    @Schema(description = "Quiz title", example = "Introduction to Java")
    String title,

    @Schema(description = "Difficulty level", example = "MEDIUM")
    Difficulty difficulty,

    @Schema(description = "Duration in minutes", example = "15")
    Integer durationMin,

    @Schema(description = "Number of questions", example = "5")
    Integer questionCount
) {}
