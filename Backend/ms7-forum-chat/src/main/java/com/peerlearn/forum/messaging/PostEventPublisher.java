package com.peerlearn.forum.messaging;

import com.peerlearn.forum.dto.event.PostCreatedEvent;

/** Publie PostCreated : RabbitMQ en mode integrated, simple log en standalone. */
public interface PostEventPublisher {
    void publish(PostCreatedEvent event);
}
