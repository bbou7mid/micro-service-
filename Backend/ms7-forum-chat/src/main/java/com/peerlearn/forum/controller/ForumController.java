package com.peerlearn.forum.controller;

import com.peerlearn.forum.dto.*;
import com.peerlearn.forum.security.CurrentUserResolver;
import com.peerlearn.forum.service.ForumService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@RestController
@RequestMapping("/api/forum")
@RequiredArgsConstructor
@Tag(name = "Forum", description = "Questions, reponses, votes et moderation")
public class ForumController {

    private final ForumService forum;
    private final CurrentUserResolver users;

    @PostMapping("/questions")
    @Operation(summary = "Poser une question (STUDENT, TEACHER)")
    @ApiResponse(responseCode = "201", description = "Question creee")
    @ApiResponse(responseCode = "400", description = "Donnees invalides ou cours inconnu")
    @ApiResponse(responseCode = "403", description = "Role non autorise")
    public ResponseEntity<QuestionResponse> ask(@Valid @RequestBody QuestionRequest request) {
        QuestionResponse created = forum.ask(request, users.resolve());
        return ResponseEntity.created(URI.create("/api/forum/questions/" + created.id())).body(created);
    }

    @GetMapping("/questions")
    @Operation(summary = "Lister les questions, les plus recentes d'abord")
    public PageResponse<QuestionResponse> list(
            @RequestParam(required = false) Long courseId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return forum.list(courseId, page, size);
    }

    @GetMapping("/questions/{id}")
    @Operation(summary = "Lire une question et ses reponses (acceptee, puis les plus votees)")
    @ApiResponse(responseCode = "200", description = "Question trouvee")
    @ApiResponse(responseCode = "404", description = "Question inconnue")
    public QuestionDetailResponse get(@PathVariable String id) {
        return forum.get(id);
    }

    @PostMapping("/questions/{id}/answers")
    @Operation(summary = "Repondre a une question")
    @ApiResponse(responseCode = "201", description = "Reponse creee")
    @ApiResponse(responseCode = "404", description = "Question inconnue")
    public ResponseEntity<AnswerResponse> answer(@PathVariable String id, @Valid @RequestBody AnswerRequest request) {
        return ResponseEntity.status(201).body(forum.answer(id, request, users.resolve()));
    }

    @PostMapping("/answers/{id}/vote")
    @Operation(summary = "Voter pour une reponse (une seule fois)")
    @ApiResponse(responseCode = "200", description = "Vote compte")
    @ApiResponse(responseCode = "403", description = "Vous etes l'auteur de la reponse")
    @ApiResponse(responseCode = "404", description = "Reponse inconnue")
    @ApiResponse(responseCode = "409", description = "Deja vote")
    public AnswerResponse vote(@PathVariable String id) {
        return forum.vote(id, users.resolve());
    }

    @PatchMapping("/answers/{id}/accept")
    @Operation(summary = "Accepter une reponse (auteur de la question)")
    @ApiResponse(responseCode = "200", description = "Reponse acceptee")
    @ApiResponse(responseCode = "403", description = "Vous n'etes pas l'auteur de la question")
    @ApiResponse(responseCode = "404", description = "Reponse inconnue")
    public AnswerResponse accept(@PathVariable String id) {
        return forum.accept(id, users.resolve());
    }

    @DeleteMapping("/questions/{id}")
    @Operation(summary = "Supprimer une question et ses reponses (TEACHER, ADMIN)")
    @ApiResponse(responseCode = "204", description = "Question supprimee")
    @ApiResponse(responseCode = "403", description = "Role non autorise")
    @ApiResponse(responseCode = "404", description = "Question inconnue")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        forum.delete(id, users.resolve());
        return ResponseEntity.noContent().build();
    }
}
