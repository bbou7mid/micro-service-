package com.peerlearn.analytics.controller;

import com.peerlearn.analytics.dto.event.PostCreatedEvent;
import com.peerlearn.analytics.dto.event.QuizSubmittedEvent;
import com.peerlearn.analytics.dto.event.SessionCompletedEvent;
import com.peerlearn.analytics.dto.event.SessionRatedEvent;
import com.peerlearn.analytics.exception.GlobalExceptionHandler;
import com.peerlearn.analytics.service.DevSeedService;
import com.peerlearn.analytics.service.EventIngestionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/dev")
@Profile("dev")
@Tag(name = "Dev tools", description = "Development-only endpoints to simulate RabbitMQ events and seed/reset the database without a broker")
public class DevToolsController {

    private final EventIngestionService ingestionService;
    private final DevSeedService seedService;

    public DevToolsController(EventIngestionService ingestionService, DevSeedService seedService) {
        this.ingestionService = ingestionService;
        this.seedService = seedService;
    }

    @PostMapping("/events/session-completed")
    @Operation(summary = "Simulate SessionCompleted event", description = "Calls EventIngestionService directly (same logic as RabbitMQ listener).")
    @ApiResponses({
            @ApiResponse(responseCode = "202", description = "Event accepted and processed"),
            @ApiResponse(responseCode = "400", description = "Invalid event payload",
                    content = @Content(schema = @Schema(implementation = GlobalExceptionHandler.ApiError.class)))
    })
    public ResponseEntity<Map<String, String>> simulateSessionCompleted(@Valid @RequestBody SessionCompletedEvent event) {
        ingestionService.handleSessionCompleted(event);
        return ResponseEntity.accepted().body(Map.of("status", "accepted", "event", "SessionCompleted"));
    }

    @PostMapping("/events/session-rated")
    @Operation(summary = "Simulate SessionRated event", description = "Calls EventIngestionService directly (same logic as RabbitMQ listener).")
    @ApiResponses({
            @ApiResponse(responseCode = "202", description = "Event accepted and processed"),
            @ApiResponse(responseCode = "400", description = "Invalid event payload",
                    content = @Content(schema = @Schema(implementation = GlobalExceptionHandler.ApiError.class)))
    })
    public ResponseEntity<Map<String, String>> simulateSessionRated(@Valid @RequestBody SessionRatedEvent event) {
        ingestionService.handleSessionRated(event);
        return ResponseEntity.accepted().body(Map.of("status", "accepted", "event", "SessionRated"));
    }

    @PostMapping("/events/quiz-submitted")
    @Operation(summary = "Simulate QuizSubmitted event", description = "Calls EventIngestionService directly (same logic as RabbitMQ listener).")
    @ApiResponses({
            @ApiResponse(responseCode = "202", description = "Event accepted and processed"),
            @ApiResponse(responseCode = "400", description = "Invalid event payload",
                    content = @Content(schema = @Schema(implementation = GlobalExceptionHandler.ApiError.class)))
    })
    public ResponseEntity<Map<String, String>> simulateQuizSubmitted(@Valid @RequestBody QuizSubmittedEvent event) {
        ingestionService.handleQuizSubmitted(event);
        return ResponseEntity.accepted().body(Map.of("status", "accepted", "event", "QuizSubmitted"));
    }

    @PostMapping("/events/post-created")
    @Operation(summary = "Simulate PostCreated event", description = "Calls EventIngestionService directly (same logic as RabbitMQ listener).")
    @ApiResponses({
            @ApiResponse(responseCode = "202", description = "Event accepted and processed"),
            @ApiResponse(responseCode = "400", description = "Invalid event payload",
                    content = @Content(schema = @Schema(implementation = GlobalExceptionHandler.ApiError.class)))
    })
    public ResponseEntity<Map<String, String>> simulatePostCreated(@Valid @RequestBody PostCreatedEvent event) {
        ingestionService.handlePostCreated(event);
        return ResponseEntity.accepted().body(Map.of("status", "accepted", "event", "PostCreated"));
    }

    @PostMapping("/seed")
    @Operation(summary = "Seed realistic demo dataset", description = "Clears existing data and seeds ~4 tutors, ~5 courses, ~8 students, ~40 sessions, ~50 quiz attempts, and ~25 forum posts.")
    @ApiResponse(responseCode = "200", description = "Database seeded")
    public ResponseEntity<Map<String, Object>> seedDatabase() {
        return ResponseEntity.ok(seedService.seed());
    }

    @DeleteMapping("/reset")
    @Operation(summary = "Reset database", description = "Empties all analytics tables.")
    @ApiResponse(responseCode = "204", description = "All tables cleared")
    public ResponseEntity<Void> resetDatabase() {
        seedService.reset();
        return ResponseEntity.noContent().build();
    }
}
