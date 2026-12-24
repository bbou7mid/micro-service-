package com.esprit.peerlearn.assessment.event;

import java.time.LocalDateTime;

/**
 * Event published when a student submits a quiz attempt.
 * TO BE SENT TO: RabbitMQ exchange 'peerlearn.events', routing key 'QuizSubmitted',
 * consumed by MS6 analytics service via queue 'analytics.quiz-submitted'.
 */
public record QuizSubmittedEvent(
    Long attemptId,
    Long quizId,
    Long courseId,
    Long studentId,
    Double score,
    Boolean passed,
    LocalDateTime submittedAt
) {}
