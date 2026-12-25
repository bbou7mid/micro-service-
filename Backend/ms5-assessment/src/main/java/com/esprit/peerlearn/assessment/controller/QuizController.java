package com.esprit.peerlearn.assessment.controller;

import com.esprit.peerlearn.assessment.dto.*;
import com.esprit.peerlearn.assessment.entity.Difficulty;
import com.esprit.peerlearn.assessment.exception.ForbiddenException;
import com.esprit.peerlearn.assessment.security.CurrentUser;
import com.esprit.peerlearn.assessment.security.CurrentUserResolver;
import com.esprit.peerlearn.assessment.service.AttemptService;
import com.esprit.peerlearn.assessment.service.QuizService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/quizzes")
@RequiredArgsConstructor
@Tag(name = "Quiz Management", description = "Endpoints for managing quizzes and attempts")
public class QuizController {

    private final QuizService quizService;
    private final AttemptService attemptService;
    private final CurrentUserResolver currentUserResolver;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
        summary = "Create a new quiz",
        description = "Creates a quiz with questions. Requires TEACHER or ADMIN role."
    )
    @ApiResponse(responseCode = "201", description = "Quiz created successfully")
    @ApiResponse(responseCode = "400", description = "Invalid request body", 
        content = @Content(schema = @Schema(implementation = com.esprit.peerlearn.assessment.exception.ErrorResponse.class)))
    @ApiResponse(responseCode = "403", description = "Forbidden - requires TEACHER or ADMIN role",
        content = @Content(schema = @Schema(implementation = com.esprit.peerlearn.assessment.exception.ErrorResponse.class)))
    public QuizResponse createQuiz(
        @Valid @RequestBody CreateQuizRequest request
    ) {
        CurrentUser user = currentUserResolver.resolve();
        
        if (!user.hasAnyRole("TEACHER", "ADMIN")) {
            throw new ForbiddenException("Only TEACHER or ADMIN can create quizzes");
        }

        return quizService.createQuiz(request, user.userId());
    }

    @GetMapping
    @Operation(summary = "List quizzes", description = "List all quizzes with optional filters")
    @ApiResponse(responseCode = "200", description = "Quizzes retrieved successfully")
    public List<QuizSummaryResponse> listQuizzes(
        @Parameter(description = "Filter by course ID") 
        @RequestParam(required = false) Long courseId,
        
        @Parameter(description = "Filter by difficulty level")
        @RequestParam(required = false) Difficulty difficulty,

        @Parameter(description = "Page number, starting at 0")
        @RequestParam(defaultValue = "0") int page,

        @Parameter(description = "Page size (1-100). Omit to get the whole list")
        @RequestParam(required = false) Integer size
    ) {
        return quizService.listQuizzes(courseId, difficulty, page, size, currentUserResolver.resolve());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get quiz by ID", description = "Get full quiz details with questions (without correct answers)")
    @ApiResponse(responseCode = "200", description = "Quiz found")
    @ApiResponse(responseCode = "404", description = "Quiz not found",
        content = @Content(schema = @Schema(implementation = com.esprit.peerlearn.assessment.exception.ErrorResponse.class)))
    public QuizResponse getQuizById(@PathVariable Long id) {
        QuizResponse quiz = quizService.getQuizById(id);
        CurrentUser user = currentUserResolver.resolve();
        if (user.userId() != null && user.hasAnyRole("STUDENT", "ADMIN")) {
            return quiz.withRemainingSeconds(attemptService.startQuiz(id, user.userId(), quiz.durationMin()));
        }
        return quiz;
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a quiz",
        description = "Author or ADMIN only. Replaces the quiz and its questions. Refused once a student has answered.")
    @ApiResponse(responseCode = "200", description = "Quiz updated")
    @ApiResponse(responseCode = "403", description = "Not the author")
    @ApiResponse(responseCode = "404", description = "Quiz not found")
    @ApiResponse(responseCode = "409", description = "The quiz already has attempts")
    public QuizResponse updateQuiz(@PathVariable Long id, @Valid @RequestBody CreateQuizRequest request) {
        return quizService.updateQuiz(id, request, currentUserResolver.resolve());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a quiz",
        description = "Author or ADMIN only. Refused once a student has answered.")
    @ApiResponse(responseCode = "204", description = "Quiz deleted")
    @ApiResponse(responseCode = "403", description = "Not the author")
    @ApiResponse(responseCode = "404", description = "Quiz not found")
    @ApiResponse(responseCode = "409", description = "The quiz already has attempts")
    public void deleteQuiz(@PathVariable Long id) {
        quizService.deleteQuiz(id, currentUserResolver.resolve());
    }

    @PostMapping("/{id}/attempts")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Submit quiz attempt", description = "Submit answers and get graded result")
    @ApiResponse(responseCode = "201", description = "Attempt submitted and graded")
    @ApiResponse(responseCode = "400", description = "Invalid request",
        content = @Content(schema = @Schema(implementation = com.esprit.peerlearn.assessment.exception.ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "Quiz not found",
        content = @Content(schema = @Schema(implementation = com.esprit.peerlearn.assessment.exception.ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "Time limit exceeded or already attempted",
        content = @Content(schema = @Schema(implementation = com.esprit.peerlearn.assessment.exception.ErrorResponse.class)))
    public AttemptResponse submitAttempt(
        @PathVariable Long id,
        @Valid @RequestBody SubmitAttemptRequest request
    ) {
        CurrentUser user = currentUserResolver.resolve();
        if (user.userId() == null || !user.hasAnyRole("STUDENT", "ADMIN")) {
            throw new ForbiddenException("Only a STUDENT can take a quiz");
        }
        return attemptService.submitAttempt(id, new SubmitAttemptRequest(user.userId(), request.answers()));
    }
}
