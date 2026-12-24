package com.peerlearn.forum.dto.event;

import java.time.LocalDateTime;

/** Contrat partage avec MS6 (queue analytics.post-created). */
public record PostCreatedEvent(String postId, Long authorId, Long courseId, LocalDateTime createdAt) {
}
