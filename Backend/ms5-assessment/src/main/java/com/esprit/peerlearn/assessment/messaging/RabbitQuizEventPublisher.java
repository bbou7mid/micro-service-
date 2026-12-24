package com.esprit.peerlearn.assessment.messaging;

import com.esprit.peerlearn.assessment.dto.event.QuizSubmittedEvent;

import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.integration.mode", havingValue = "integrated")
public class RabbitQuizEventPublisher implements QuizEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    /** Retourne seulement quand le broker a confirme ; leve une exception sinon. */
    @Override
    public void publish(QuizSubmittedEvent event) {
        rabbitTemplate.invoke(operations -> {
            operations.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.RK_QUIZ_SUBMITTED, event, message -> {
                // sans __TypeId__ : MS6 ne connait pas la classe Java de MS5
                message.getMessageProperties().getHeaders().remove("__TypeId__");
                return message;
            });
            operations.waitForConfirmsOrDie(5000);
            return null;
        });
    }
}
