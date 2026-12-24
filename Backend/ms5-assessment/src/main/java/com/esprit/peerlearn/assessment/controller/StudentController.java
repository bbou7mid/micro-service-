package com.esprit.peerlearn.assessment.controller;

import com.esprit.peerlearn.assessment.dto.StudentResultsResponse;
import com.esprit.peerlearn.assessment.exception.ForbiddenException;
import com.esprit.peerlearn.assessment.security.CurrentUser;
import com.esprit.peerlearn.assessment.security.CurrentUserResolver;
import com.esprit.peerlearn.assessment.service.AttemptService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/students")
@RequiredArgsConstructor
@Tag(name = "Student Results", description = "Endpoints for retrieving student quiz results")
public class StudentController {

    private final AttemptService attemptService;
    private final CurrentUserResolver currentUserResolver;

    @GetMapping("/{id}/results")
    @Operation(summary = "Get student results", description = "Get all quiz results for a student")
    @ApiResponse(responseCode = "200", description = "Results retrieved successfully")
    @ApiResponse(responseCode = "404", description = "No results found for student",
        content = @Content(schema = @Schema(implementation = com.esprit.peerlearn.assessment.exception.ErrorResponse.class)))
    public StudentResultsResponse getStudentResults(@PathVariable Long id) {
        CurrentUser user = currentUserResolver.resolve();
        if (!user.hasAnyRole("TEACHER", "ADMIN") && !id.equals(user.userId())) {
            throw new ForbiddenException("Students can only see their own results");
        }
        return attemptService.getStudentResults(id);
    }
}
