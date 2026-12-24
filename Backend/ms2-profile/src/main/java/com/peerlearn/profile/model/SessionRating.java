package com.peerlearn.profile.model;

import jakarta.persistence.*;

/**
 * Trace d'une evaluation deja integree a la reputation d'un tuteur.
 * La contrainte d'unicite sur sessionId rend le traitement de SessionRated idempotent
 * (un message rejoue par RabbitMQ n'est pas compte deux fois).
 */
@Entity
@Table(name = "session_rating")
public class SessionRating {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private Long sessionId;

    @Column(nullable = false)
    private Long profileId;

    @Column(nullable = false)
    private int ratingValue;

    protected SessionRating() {}

    public SessionRating(Long sessionId, Long profileId, int ratingValue) {
        this.sessionId = sessionId;
        this.profileId = profileId;
        this.ratingValue = ratingValue;
    }

    public Long getId() { return id; }
    public Long getSessionId() { return sessionId; }
    public Long getProfileId() { return profileId; }
    public int getRatingValue() { return ratingValue; }
}
