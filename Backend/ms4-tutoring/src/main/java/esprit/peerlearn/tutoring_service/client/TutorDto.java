package esprit.peerlearn.tutoring_service.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TutorDto(Long id, Long accountId, String fullName, String level) {
}
