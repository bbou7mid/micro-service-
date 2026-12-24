package esprit.peerlearn.tutoring_service.messaging;

import java.time.LocalDateTime;

public record SessionRatedEvent(Long sessionId, Long tutorId,
        Integer rating, LocalDateTime ratedAt) {}
