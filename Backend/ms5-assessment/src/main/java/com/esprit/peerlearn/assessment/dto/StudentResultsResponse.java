package com.esprit.peerlearn.assessment.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Student's quiz results summary")
public record StudentResultsResponse(
    @Schema(description = "Student ID", example = "42")
    Long studentId,

    @Schema(description = "Total number of attempts", example = "3")
    Integer attemptsCount,

    @Schema(description = "Average score across all attempts", example = "72.33")
    Double averageScore,

    @Schema(description = "List of all attempt results")
    List<AttemptResultResponse> results
) {}
