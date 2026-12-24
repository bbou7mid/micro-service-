package esprit.peerlearn.tutoring_service.messaging;

import java.time.LocalDateTime;

public record SessionCompletedEvent(Long sessionId, Long tutorId, Long studentId,
        Long courseId, Integer durationMin, LocalDateTime completedAt) {}
