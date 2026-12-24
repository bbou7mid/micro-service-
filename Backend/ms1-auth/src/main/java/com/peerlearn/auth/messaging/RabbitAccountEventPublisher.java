package com.peerlearn.auth.messaging;

import com.peerlearn.auth.dto.event.AccountRegisteredEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "auth.messaging.enabled", havingValue = "true")
public class RabbitAccountEventPublisher implements AccountEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(RabbitAccountEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public RabbitAccountEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @Override
    public void publishAccountRegistered(AccountRegisteredEvent event) {
        rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE_NAME, RabbitConfig.RK_ACCOUNT_REGISTERED, event);
        log.info("Published AccountRegistered event to exchange={} routingKey={} accountId={}",
                RabbitConfig.EXCHANGE_NAME, RabbitConfig.RK_ACCOUNT_REGISTERED, event.accountId());
    }
}
