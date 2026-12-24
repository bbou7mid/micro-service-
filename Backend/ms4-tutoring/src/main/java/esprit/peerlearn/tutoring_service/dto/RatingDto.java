package esprit.peerlearn.tutoring_service.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record RatingDto(@NotNull @Min(1) @Max(5) Integer rating) {
}
