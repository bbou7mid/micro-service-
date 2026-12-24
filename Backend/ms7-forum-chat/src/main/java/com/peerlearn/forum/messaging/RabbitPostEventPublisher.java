package com.peerlearn.forum.messaging;

import com.peerlearn.forum.dto.event.PostCreatedEvent;

import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.integration.mode", havingValue = "integrated")
public class RabbitPostEventPublisher implements PostEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    /** Retourne seulement quand le broker a confirme ; leve une exception sinon. */
    @Override
    public void publish(PostCreatedEvent event) {
        rabbitTemplate.invoke(operations -> {
            operations.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.RK_POST_CREATED, event, message -> {
                // sans __TypeId__ : MS6 ne connait pas la classe Java de MS7
                message.getMessageProperties().getHeaders().remove("__TypeId__");
                return message;
            });
            operations.waitForConfirmsOrDie(5000);
            return null;
        });
    }
}
