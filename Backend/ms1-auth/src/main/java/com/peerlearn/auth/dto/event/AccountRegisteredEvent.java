package com.peerlearn.auth.dto.event;

import com.peerlearn.auth.entity.Role;

import java.time.LocalDateTime;

/**
 * RabbitMQ domain event published on exchange 'peerlearn.events' with routing key 'AccountRegistered'
 * whenever a new user registers. Consumed by MS2 Profile (queue 'profile.account-registered').
 */
public record AccountRegisteredEvent(
        Long accountId,
        String keycloakId,
        String email,
        String fullName,
        Role role,
        LocalDateTime registeredAt
) {
}
