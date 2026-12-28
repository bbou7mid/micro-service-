package com.peerlearn.auth.service;

import com.peerlearn.auth.entity.Account;
import com.peerlearn.auth.entity.PasswordResetToken;
import com.peerlearn.auth.idp.IdentityProviderClient;
import com.peerlearn.auth.mail.PasswordResetRequested;
import com.peerlearn.auth.repository.AccountRepository;
import com.peerlearn.auth.repository.PasswordResetTokenRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

/** Mot de passe oublie : un lien secret envoye par e-mail permet d'en choisir un nouveau. */
@Service
public class PasswordResetService {

    /** Une seule demande par minute et par compte, pour ne pas remplir une boite mail. */
    private static final long SECONDS_BETWEEN_EMAILS = 60;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final AccountRepository accounts;
    private final PasswordResetTokenRepository tokens;
    private final IdentityProviderClient identityProvider;
    private final PasswordEncoder passwordEncoder;
    private final ApplicationEventPublisher events;
    private final long validityMinutes;

    public PasswordResetService(
            AccountRepository accounts,
            PasswordResetTokenRepository tokens,
            IdentityProviderClient identityProvider,
            PasswordEncoder passwordEncoder,
            ApplicationEventPublisher events,
            @Value("${auth.password-reset.validity-minutes}") long validityMinutes
    ) {
        this.accounts = accounts;
        this.tokens = tokens;
        this.identityProvider = identityProvider;
        this.passwordEncoder = passwordEncoder;
        this.events = events;
        this.validityMinutes = validityMinutes;
    }

    /** Ne dit jamais si l'adresse existe : sinon n'importe qui pourrait chercher les inscrits. */
    @Transactional
    public void request(String email) {
        accounts.findByEmailIgnoreCase(email.trim().toLowerCase(Locale.ROOT))
                .filter(Account::isEnabled)
                .filter(this::canReceiveEmail)
                .ifPresent(this::createLink);
    }

    private boolean canReceiveEmail(Account account) {
        LocalDateTime limit = LocalDateTime.now().minusSeconds(SECONDS_BETWEEN_EMAILS);
        return tokens.findById(account.getId()).map(t -> t.getCreatedAt().isBefore(limit)).orElse(true);
    }

    private void createLink(Account account) {
        byte[] secret = new byte[32];
        RANDOM.nextBytes(secret);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(secret);
        LocalDateTime now = LocalDateTime.now();
        tokens.save(new PasswordResetToken(account.getId(), hash(token), now, now.plusMinutes(validityMinutes)));
        events.publishEvent(new PasswordResetRequested(account.getEmail(), account.getFullName(), token, hash(token)));
    }

    /** Si Keycloak ne repond pas, rien n'est change et le lien reste utilisable. */
    @Transactional
    public void reset(String token, String newPassword) {
        PasswordResetToken link = tokens.findByTokenHash(hash(token))
                .filter(t -> t.getExpiresAt().isAfter(LocalDateTime.now()))
                .orElseThrow(PasswordResetService::invalidLink);
        Account account = accounts.findById(link.getAccountId())
                .filter(Account::isEnabled)
                .orElseThrow(PasswordResetService::invalidLink);

        account.setPasswordHash(passwordEncoder.encode(newPassword));
        accounts.save(account);
        tokens.delete(link);
        tokens.flush();
        identityProvider.resetPassword(account.getEmail(), newPassword);
    }

    private static IllegalArgumentException invalidLink() {
        return new IllegalArgumentException("This password reset link is invalid or expired");
    }

    private static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
