package esprit.peerlearn.tutoring_service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record HelpRequestDto(
        @NotNull Long studentId,
        @NotNull Long courseId,
        @NotBlank String topic
) {
}
