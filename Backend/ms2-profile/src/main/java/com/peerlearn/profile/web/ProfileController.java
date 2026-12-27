package com.peerlearn.profile.web;

import com.peerlearn.profile.config.AuthUser;
import com.peerlearn.profile.dto.*;
import com.peerlearn.profile.service.ProfileService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/profiles")
public class ProfileController {

    private final ProfileService service;

    public ProfileController(ProfileService service) {
        this.service = service;
    }

    /** 201, 400, 403, 409 */
    @PostMapping
    public ResponseEntity<ProfileResponse> create(@Valid @RequestBody ProfileRequest request,
                                                  @AuthenticationPrincipal AuthUser caller) {
        Long accountId = request.accountId() != null ? request.accountId()
                : (caller != null ? caller.accountId() : null);
        ProfileResponse created = service.create(accountId, request.fullName(), request.level(), caller);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    /** 200 : tuteurs d'une matiere (courseId obligatoire), tries par note decroissante. Appele par MS4. */
    @GetMapping("/tutors")
    public List<ProfileResponse> tutors(@RequestParam Long courseId) {
        return service.listTutors(courseId);
    }

    /** Extra : retrouver le profil d'un compte MS1 (le front ne connait que l'accountId). 200, 404 */
    @GetMapping("/by-account/{accountId}")
    public ProfileResponse byAccount(@PathVariable Long accountId) {
        return service.getByAccount(accountId);
    }

    /** 200, 404 */
    @GetMapping("/{id}")
    public ProfileResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    /** 200, 400, 403, 404 */
    @PutMapping("/{id}")
    public ProfileResponse update(@PathVariable Long id, @Valid @RequestBody UpdateProfileRequest request,
                                  @AuthenticationPrincipal AuthUser caller) {
        return service.update(id, request, caller);
    }

    /** 201, 400, 403, 404 */
    @PostMapping("/{id}/subjects")
    public ResponseEntity<SubjectResponse> addSubject(@PathVariable Long id,
                                                      @Valid @RequestBody SubjectRequest request,
                                                      @AuthenticationPrincipal AuthUser caller) {
        return ResponseEntity.status(201).body(service.addSubject(id, request, caller));
    }

    /** 201, 400, 403, 404 */
    @PostMapping("/{id}/availabilities")
    public ResponseEntity<AvailabilityResponse> addAvailability(@PathVariable Long id,
                                                                @Valid @RequestBody AvailabilityRequest request,
                                                                @AuthenticationPrincipal AuthUser caller) {
        return ResponseEntity.status(201).body(service.addAvailability(id, request, caller));
    }

    /** 200, 404 */
    @GetMapping("/{id}/reputation")
    public ReputationResponse reputation(@PathVariable Long id) {
        return service.reputation(id);
    }
}
