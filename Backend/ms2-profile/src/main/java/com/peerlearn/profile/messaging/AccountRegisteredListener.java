package com.peerlearn.profile.messaging;

import com.peerlearn.profile.event.AccountRegisteredEvent;
import com.peerlearn.profile.service.ProfileService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "profile.messaging.enabled", havingValue = "true")
public class AccountRegisteredListener {

    private static final Logger log = LoggerFactory.getLogger(AccountRegisteredListener.class);

    private final ProfileService profileService;

    public AccountRegisteredListener(ProfileService profileService) {
        this.profileService = profileService;
    }

    @RabbitListener(queues = RabbitConfig.QUEUE_ACCOUNT_REGISTERED)
    public void onAccountRegistered(AccountRegisteredEvent event) {
        log.info("AccountRegistered recu : {}", event);
        profileService.createFromAccount(event);
    }
}
