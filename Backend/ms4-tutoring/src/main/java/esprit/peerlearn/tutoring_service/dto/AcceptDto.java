package esprit.peerlearn.tutoring_service.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record AcceptDto(
        @NotNull Long tutorId,
        @NotNull @Future LocalDateTime scheduledAt,
        @Min(15) int durationMin
) {
}
