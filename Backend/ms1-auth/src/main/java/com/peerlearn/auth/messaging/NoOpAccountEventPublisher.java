package com.peerlearn.auth.messaging;

import com.peerlearn.auth.dto.event.AccountRegisteredEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "auth.messaging.enabled", havingValue = "false", matchIfMissing = true)
public class NoOpAccountEventPublisher implements AccountEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(NoOpAccountEventPublisher.class);

    @Override
    public void publishAccountRegistered(AccountRegisteredEvent event) {
        log.info("[RabbitMQ disabled] Would publish AccountRegistered event: accountId={}, email={}, role={}",
                event.accountId(), event.email(), event.role());
    }
}
