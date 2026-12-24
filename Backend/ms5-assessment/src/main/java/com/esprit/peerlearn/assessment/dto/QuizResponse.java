package com.esprit.peerlearn.assessment.dto;

import com.esprit.peerlearn.assessment.entity.Difficulty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "Quiz with full details and questions")
public record QuizResponse(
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

    @Schema(description = "Creation timestamp", example = "2024-01-15T10:30:00")
    LocalDateTime createdAt,

    @Schema(description = "List of questions (without correct answers)")
    List<QuestionResponse> questions,

    @Schema(description = "Seconds left for the student who opened the quiz (absent for a teacher)", example = "540")
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    Long remainingSeconds
) {
    public QuizResponse withRemainingSeconds(long seconds) {
        return new QuizResponse(id, courseId, title, difficulty, durationMin, createdAt, questions, seconds);
    }
}
