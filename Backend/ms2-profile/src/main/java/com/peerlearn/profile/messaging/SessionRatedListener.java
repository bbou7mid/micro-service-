package com.peerlearn.profile.messaging;

import com.peerlearn.profile.event.SessionRatedEvent;
import com.peerlearn.profile.service.ProfileService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "profile.messaging.enabled", havingValue = "true")
public class SessionRatedListener {

    private static final Logger log = LoggerFactory.getLogger(SessionRatedListener.class);

    private final ProfileService profileService;

    public SessionRatedListener(ProfileService profileService) {
        this.profileService = profileService;
    }

    @RabbitListener(queues = RabbitConfig.QUEUE_SESSION_RATED)
    public void onSessionRated(SessionRatedEvent event) {
        log.info("SessionRated recu : {}", event);
        profileService.applySessionRated(event);
    }
}
