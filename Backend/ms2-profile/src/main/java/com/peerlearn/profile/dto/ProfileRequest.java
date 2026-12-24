package com.peerlearn.profile.dto;

import jakarta.validation.constraints.NotBlank;

/** Creation d'un profil. accountId est optionnel : par defaut, le compte de l'appelant authentifie. */
public record ProfileRequest(
        Long accountId,
        @NotBlank String fullName,
        String level) {
}
