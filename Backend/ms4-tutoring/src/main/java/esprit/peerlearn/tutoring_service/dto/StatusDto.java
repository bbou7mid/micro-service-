package esprit.peerlearn.tutoring_service.dto;

import esprit.peerlearn.tutoring_service.entity.SessionStatus;
import jakarta.validation.constraints.NotNull;

public record StatusDto(@NotNull SessionStatus status) {
}
