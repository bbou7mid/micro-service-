package com.esprit.peerlearn.assessment.messaging;

import com.esprit.peerlearn.assessment.dto.event.QuizSubmittedEvent;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Logging implementation for standalone mode.
 * Logs events as JSON instead of publishing to RabbitMQ.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.integration.mode", havingValue = "standalone", matchIfMissing = true)
public class LoggingQuizEventPublisher implements QuizEventPublisher {

    private final ObjectMapper objectMapper;

    @Override
    public void publish(QuizSubmittedEvent event) {
        try {
            String json = objectMapper.writeValueAsString(event);
            log.info("QuizSubmittedEvent: {}", json);
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize event", e);
        }
    }
}
