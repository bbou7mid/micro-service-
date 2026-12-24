package com.esprit.peerlearn.assessment.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

@Schema(description = "Question with options and correct answer")
public record QuestionRequest(
    
    @NotBlank(message = "text is required")
    @Schema(description = "Question text", example = "Quelle est la différence entre == et .equals() en Java?")
    String text,

    @NotEmpty(message = "options list cannot be empty")
    @Size(min = 2, message = "at least 2 options required")
    @Schema(description = "Answer options", example = "[\"== compare les références\", \".equals() compare les valeurs\", \"Aucune différence\", \"Les deux comparent les valeurs\"]")
    List<@NotBlank(message = "an option cannot be blank") @Size(max = 255, message = "an option must not exceed 255 characters") String> options,

    @NotBlank(message = "correctAnswer is required")
    @Schema(description = "Correct answer (must be in options)", example = "== compare les références")
    @Size(max = 255, message = "correctAnswer must not exceed 255 characters")
    String correctAnswer
) {}
