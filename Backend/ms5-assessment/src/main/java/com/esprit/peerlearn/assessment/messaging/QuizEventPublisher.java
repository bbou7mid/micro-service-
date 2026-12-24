package com.esprit.peerlearn.assessment.messaging;

import com.esprit.peerlearn.assessment.dto.event.QuizSubmittedEvent;

/** Publie QuizSubmitted : RabbitMQ en mode integrated, simple log en standalone. */
public interface QuizEventPublisher {
    void publish(QuizSubmittedEvent event);
}
