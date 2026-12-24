package com.peerlearn.auth.controller;

import com.peerlearn.auth.service.DevSeedService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/dev")
@Profile("dev | h2")
@Tag(name = "Dev tools", description = "Development-only endpoints to seed demo accounts or reset the database")
public class DevController {

    private final DevSeedService devSeedService;

    public DevController(DevSeedService devSeedService) {
        this.devSeedService = devSeedService;
    }

    @PostMapping("/seed")
    @Operation(summary = "Seed demo accounts (ADMIN, TEACHER, STUDENT, disabled)")
    public ResponseEntity<Map<String, Object>> seed() {
        return ResponseEntity.ok(devSeedService.seedIfEmpty());
    }

    @DeleteMapping("/reset")
    @Operation(summary = "Delete all accounts")
    public ResponseEntity<Map<String, String>> reset() {
        devSeedService.resetAll();
        return ResponseEntity.ok(Map.of("status", "reset", "message", "All auth accounts cleared"));
    }
}
