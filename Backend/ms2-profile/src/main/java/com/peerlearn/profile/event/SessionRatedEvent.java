package com.peerlearn.profile.event;

/**
 * Produit par MS4 (tutoring) sur peerlearn.events, routing key SessionRated.
 * Aligne sur com.peerlearn.analytics.dto.event.SessionRatedEvent (MS6).
 * tutorId = identifiant du PROFIL du tuteur dans MS2 (celui renvoye par GET /api/profiles/tutors).
 */
public record SessionRatedEvent(
        Long sessionId,
        Long tutorId,
        Integer rating,
        Object ratedAt
) {
}
