package com.esprit.peerlearn.assessment.event;

/**
 * Publisher for quiz-related events.
 * TO BE REPLACED: Implement with Spring AMQP RabbitTemplate.
 */
public interface QuizEventPublisher {
    void publish(QuizSubmittedEvent event);
}
