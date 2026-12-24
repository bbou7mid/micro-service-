package com.peerlearn.profile.event;

/**
 * Produit par MS1 (auth) sur l'exchange peerlearn.events, routing key AccountRegistered.
 * Aligne sur com.peerlearn.auth.dto.event.AccountRegisteredEvent (role = nom de l'enum Role,
 * registeredAt = LocalDateTime : tableau ou chaine ISO selon la configuration Jackson, donc Object).
 */
public record AccountRegisteredEvent(
        Long accountId,
        String keycloakId,
        String email,
        String fullName,
        String role,
        Object registeredAt
) {
}
