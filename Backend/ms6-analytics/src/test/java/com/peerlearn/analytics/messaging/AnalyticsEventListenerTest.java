package com.peerlearn.analytics.messaging;

import com.peerlearn.analytics.service.EventIngestionService;
import com.rabbitmq.client.Channel;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.rabbit.listener.AbstractMessageListenerContainer;
import org.springframework.amqp.rabbit.listener.RabbitListenerEndpointRegistry;
import org.springframework.amqp.rabbit.listener.api.ChannelAwareMessageListener;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.amqp.RabbitAutoConfiguration;
import org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration;
import org.springframework.boot.autoconfigure.validation.ValidationAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/** MS4 sends its own Java class name in the __TypeId__ header: MS6 must ignore it. No broker needed. */
class AnalyticsEventListenerTest {

    private final EventIngestionService ingestion = mock(EventIngestionService.class);

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(JacksonAutoConfiguration.class,
                    ValidationAutoConfiguration.class, RabbitAutoConfiguration.class))
            .withUserConfiguration(RabbitConfig.class, AnalyticsEventListener.class)
            .withBean(EventIngestionService.class, () -> ingestion)
            .withPropertyValues("analytics.messaging.enabled=true",
                    "spring.rabbitmq.listener.simple.auto-startup=false");

    @Test
    void sessionCompletedFromMs4_isIngested() {
        deliver("SessionCompleted", "SessionCompletedEvent",
                "{\"sessionId\":1,\"tutorId\":68,\"studentId\":3,\"courseId\":4,\"durationMin\":60,"
                        + "\"completedAt\":\"2026-12-24T22:50:21.755664033\"}");
        verify(ingestion).handleSessionCompleted(argThat(e -> e.sessionId() == 1L && e.durationMin() == 60));
    }

    @Test
    void sessionRatedFromMs4_isIngested() {
        deliver("SessionRated", "SessionRatedEvent",
                "{\"sessionId\":1,\"tutorId\":68,\"rating\":4,\"ratedAt\":\"2026-12-24T22:50:23.567565790\"}");
        verify(ingestion).handleSessionRated(argThat(e -> e.sessionId() == 1L && e.rating() == 4));
    }

    private void deliver(String routingKey, String type, String json) {
        Message message = MessageBuilder.withBody(json.getBytes(StandardCharsets.UTF_8))
                .setContentType("application/json")
                .setContentEncoding("UTF-8")
                .setReceivedRoutingKey(routingKey)
                .setHeader("__TypeId__", "esprit.peerlearn.tutoring_service.messaging." + type)
                .build();
        runner.run(context -> {
            var container = context.getBean(RabbitListenerEndpointRegistry.class).getListenerContainers().stream()
                    .map(AbstractMessageListenerContainer.class::cast)
                    .filter(c -> Arrays.asList(c.getQueueNames()).contains(RabbitConfig.QUEUE_SESSION_EVENTS))
                    .findFirst().orElseThrow();
            ((ChannelAwareMessageListener) container.getMessageListener()).onMessage(message, mock(Channel.class));
        });
    }
}
