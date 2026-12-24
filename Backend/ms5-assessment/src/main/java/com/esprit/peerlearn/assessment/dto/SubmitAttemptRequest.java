package com.esprit.peerlearn.assessment.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

@Schema(description = "Request to submit quiz attempt")
public record SubmitAttemptRequest(

    @Schema(description = "Ignored: taken from the JWT", accessMode = Schema.AccessMode.READ_ONLY)
    Long studentId,

    @NotEmpty(message = "answers list cannot be empty")
    @Valid
    @Schema(description = "Student's answers")
    List<@NotNull(message = "an answer cannot be null") AnswerRequest> answers
) {}
