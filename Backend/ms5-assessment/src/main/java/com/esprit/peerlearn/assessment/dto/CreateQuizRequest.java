package com.esprit.peerlearn.assessment.dto;

import com.esprit.peerlearn.assessment.entity.Difficulty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

@Schema(description = "Request to create a new quiz")
public record CreateQuizRequest(
    
    @NotNull(message = "courseId is required")
    @Min(value = 1, message = "courseId must be greater than 0")
    @Schema(description = "Course identifier", example = "1")
    Long courseId,

    @NotBlank(message = "title is required")
    @Schema(description = "Quiz title", example = "Introduction to Java")
    @Size(max = 255, message = "title must not exceed 255 characters")
    String title,

    @NotNull(message = "difficulty is required")
    @Schema(description = "Quiz difficulty level", example = "MEDIUM")
    Difficulty difficulty,

    @NotNull(message = "durationMin is required")
    @Min(value = 1, message = "durationMin must be at least 1 minute")
    @Schema(description = "Quiz duration in minutes", example = "15")
    Integer durationMin,

    @NotEmpty(message = "questions list cannot be empty")
    @Valid
    @Schema(description = "List of questions")
    List<@NotNull(message = "a question cannot be null") QuestionRequest> questions
) {}
