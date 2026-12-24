package esprit.peerlearn.tutoring_service.controller;

import esprit.peerlearn.tutoring_service.client.TutorDto;
import esprit.peerlearn.tutoring_service.config.AuthUser;
import esprit.peerlearn.tutoring_service.dto.AcceptDto;
import esprit.peerlearn.tutoring_service.dto.HelpRequestDto;
import esprit.peerlearn.tutoring_service.dto.RatingDto;
import esprit.peerlearn.tutoring_service.dto.StatusDto;
import esprit.peerlearn.tutoring_service.entity.HelpRequest;
import esprit.peerlearn.tutoring_service.entity.TutoringSession;
import esprit.peerlearn.tutoring_service.service.TutoringService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tutoring")
@RequiredArgsConstructor
public class TutoringController {

    private final TutoringService service;

    @PostMapping("/requests")
    public ResponseEntity<HelpRequest> createRequest(@Valid @RequestBody HelpRequestDto dto,
                                                     @AuthenticationPrincipal AuthUser user) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createRequest(dto, user));
    }

    @GetMapping("/requests/{id}/tutors")
    public List<TutorDto> proposeTutors(
            @PathVariable Long id,
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        return service.proposeTutors(id, authorization);
    }

    @PostMapping("/requests/{id}/accept")
    public ResponseEntity<TutoringSession> accept(
            @PathVariable Long id,
            @Valid @RequestBody AcceptDto dto,
            @AuthenticationPrincipal AuthUser user,
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.accept(id, dto, user, authorization));
    }

    @GetMapping("/sessions")
    public List<TutoringSession> sessions(
            @AuthenticationPrincipal AuthUser user,
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        return service.sessionsOf(user, authorization);
    }

    @PatchMapping("/sessions/{id}/status")
    public TutoringSession changeStatus(
            @PathVariable Long id,
            @Valid @RequestBody StatusDto dto,
            @AuthenticationPrincipal AuthUser user,
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        return service.changeStatus(id, dto.status(), user, authorization);
    }

    @PostMapping("/sessions/{id}/rating")
    public TutoringSession rate(
            @PathVariable Long id,
            @Valid @RequestBody RatingDto dto,
            @AuthenticationPrincipal AuthUser user) {
        return service.rate(id, dto.rating(), user);
    }
}
