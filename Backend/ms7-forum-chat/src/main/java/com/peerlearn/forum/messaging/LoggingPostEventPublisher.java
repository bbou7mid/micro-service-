package com.peerlearn.forum.messaging;

import com.peerlearn.forum.dto.event.PostCreatedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@ConditionalOnProperty(name = "app.integration.mode", havingValue = "standalone", matchIfMissing = true)
public class LoggingPostEventPublisher implements PostEventPublisher {
    @Override
    public void publish(PostCreatedEvent event) {
        log.info("PostCreated: {}", event);
    }
}
