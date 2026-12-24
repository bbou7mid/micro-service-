package com.esprit.peerlearn.assessment.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Student answer for a question")
public record AnswerRequest(
    
    @NotNull(message = "questionId is required")
    @Schema(description = "Question ID", example = "1")
    Long questionId,

    @Schema(description = "Student's answer (can be null for skipped questions)", example = "== compare les références")
    String answer
) {}
