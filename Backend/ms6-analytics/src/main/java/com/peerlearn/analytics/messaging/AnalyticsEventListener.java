package com.peerlearn.analytics.messaging;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.peerlearn.analytics.dto.event.PostCreatedEvent;
import com.peerlearn.analytics.dto.event.QuizSubmittedEvent;
import com.peerlearn.analytics.dto.event.SessionCompletedEvent;
import com.peerlearn.analytics.dto.event.SessionRatedEvent;
import com.peerlearn.analytics.service.EventIngestionService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Thin RabbitMQ listener adapter. Validates and delegates to EventIngestionService.
 * Invalid payloads are logged and discarded (no exception rethrown to avoid infinite requeue loops).
 */
@Component
@ConditionalOnProperty(name = "analytics.messaging.enabled", havingValue = "true")
public class AnalyticsEventListener {

    private static final Logger log = LoggerFactory.getLogger(AnalyticsEventListener.class);

    private final EventIngestionService ingestionService;
    private final ObjectMapper objectMapper;
    private final Validator validator;

    public AnalyticsEventListener(EventIngestionService ingestionService,
                                  ObjectMapper objectMapper,
                                  Validator validator) {
        this.ingestionService = ingestionService;
        this.objectMapper = objectMapper;
        this.validator = validator;
    }

    @RabbitListener(queues = RabbitConfig.QUEUE_SESSION_EVENTS)
    public void onSessionEvent(Message message) {
        String routingKey = message.getMessageProperties().getReceivedRoutingKey();
        try {
            JsonNode root = objectMapper.readTree(message.getBody());
            if (RabbitConfig.RK_SESSION_RATED.equals(routingKey) || (routingKey == null && root.has("rating"))) {
                SessionRatedEvent event = objectMapper.treeToValue(root, SessionRatedEvent.class);
                if (isValid(event)) {
                    ingestionService.handleSessionRated(event);
                }
            } else {
                SessionCompletedEvent event = objectMapper.treeToValue(root, SessionCompletedEvent.class);
                if (isValid(event)) {
                    ingestionService.handleSessionCompleted(event);
                }
            }
        } catch (Exception ex) {
            log.error("Failed to process session event (routingKey={}), discarding: {}", routingKey, ex.getMessage());
        }
    }

    @RabbitListener(queues = RabbitConfig.QUEUE_QUIZ_SUBMITTED)
    public void onQuizSubmitted(Message message) {
        try {
            QuizSubmittedEvent event = objectMapper.readValue(message.getBody(), QuizSubmittedEvent.class);
            if (isValid(event)) {
                ingestionService.handleQuizSubmitted(event);
            }
        } catch (Exception ex) {
            log.error("Failed to process QuizSubmitted event, discarding: {}", ex.getMessage());
        }
    }

    @RabbitListener(queues = RabbitConfig.QUEUE_POST_CREATED)
    public void onPostCreated(Message message) {
        try {
            PostCreatedEvent event = objectMapper.readValue(message.getBody(), PostCreatedEvent.class);
            if (isValid(event)) {
                ingestionService.handlePostCreated(event);
            }
        } catch (Exception ex) {
            log.error("Failed to process PostCreated event, discarding: {}", ex.getMessage());
        }
    }

    private <T> boolean isValid(T event) {
        if (event == null) {
            log.warn("Received null event payload, discarding.");
            return false;
        }
        Set<ConstraintViolation<T>> violations = validator.validate(event);
        if (!violations.isEmpty()) {
            log.warn("Invalid event payload {}, violations: {}, discarding.", event, violations);
            return false;
        }
        return true;
    }
}
