package com.esprit.peerlearn.assessment.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Question details without correct answer")
public record QuestionResponse(
    @Schema(description = "Question ID", example = "1")
    Long id,

    @Schema(description = "Question text", example = "Quelle est la différence entre == et .equals() en Java?")
    String text,

    @Schema(description = "Answer options", example = "[\"== compare les références\", \".equals() compare les valeurs\"]")
    List<String> options
) {}
