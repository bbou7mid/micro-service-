package tn.esprit.peerlearn.ms3courseresource.event;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.event.TransactionPhase;

import tn.esprit.peerlearn.ms3courseresource.config.RabbitMQConfig;

@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(
        name = "peerlearn.rabbitmq.enabled",
        havingValue = "true"
)
public class CourseEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publishCourseCreated(CourseCreatedEvent event) {

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE,
                RabbitMQConfig.ROUTING_KEY,
                event
        );

        log.info("CourseCreated event published: {}", event.getCourseId());
    }
}
