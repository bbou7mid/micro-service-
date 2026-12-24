package com.peerlearn.auth.messaging;

import com.peerlearn.auth.dto.event.AccountRegisteredEvent;

public interface AccountEventPublisher {

    void publishAccountRegistered(AccountRegisteredEvent event);
}
