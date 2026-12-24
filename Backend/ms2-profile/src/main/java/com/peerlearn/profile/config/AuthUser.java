package com.peerlearn.profile.config;

/** Identite de l'appelant (principal Spring Security), issue du JWT ou des en-tetes X-User-* de la gateway. */
public record AuthUser(Long accountId, String email, String role) {
}
