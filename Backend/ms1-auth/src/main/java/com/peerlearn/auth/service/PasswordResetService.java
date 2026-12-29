package com.peerlearn.auth.service;

import com.peerlearn.auth.entity.Account;
import com.peerlearn.auth.entity.PasswordResetToken;
import com.peerlearn.auth.exception.InvalidResetCodeException;
import com.peerlearn.auth.idp.IdentityProviderClient;
import com.peerlearn.auth.mail.PasswordResetRequested;
import com.peerlearn.auth.repository.AccountRepository;
import com.peerlearn.auth.repository.PasswordResetTokenRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Locale;

/** Mot de passe oublie : un code secret envoye par e-mail permet d'en choisir un nouveau. */
@Service
public class PasswordResetService {

    /** Une seule demande par minute et par compte, pour ne pas remplir une boite mail. */
    private static final long SECONDS_BETWEEN_EMAILS = 60;
    /** Avec 8 chiffres et 5 essais par code, on ne peut pas deviner. */
    private static final int MAX_ATTEMPTS = 5;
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
                .ifPresent(this::createCode);
    }

    private boolean canReceiveEmail(Account account) {
        LocalDateTime limit = LocalDateTime.now().minusSeconds(SECONDS_BETWEEN_EMAILS);
        return tokens.findById(account.getId()).map(t -> t.getCreatedAt().isBefore(limit)).orElse(true);
    }

    private void createCode(Account account) {
        String code = "%08d".formatted(RANDOM.nextInt(100_000_000));
        String hash = passwordEncoder.encode(code);
        LocalDateTime now = LocalDateTime.now();
        tokens.save(new PasswordResetToken(account.getId(), hash, now, now.plusMinutes(validityMinutes)));
        events.publishEvent(new PasswordResetRequested(account.getEmail(), account.getFullName(), code, hash));
    }

    /** Si Keycloak ne repond pas, rien n'est change et le code reste utilisable. Un code faux est toujours compte. */
    @Transactional(noRollbackFor = InvalidResetCodeException.class)
    public void reset(String email, String code, String newPassword) {
        Account account = accounts.findByEmailIgnoreCase(email.trim().toLowerCase(Locale.ROOT))
                .filter(Account::isEnabled)
                .orElseThrow(InvalidResetCodeException::new);
        PasswordResetToken saved = tokens.findByAccountId(account.getId())
                .filter(t -> t.getExpiresAt().isAfter(LocalDateTime.now()))
                .filter(t -> t.getAttempts() < MAX_ATTEMPTS)
                .orElseThrow(InvalidResetCodeException::new);
        // l'utilisateur peut recopier le code avec un espace
        if (!passwordEncoder.matches(code.replaceAll("\\D", ""), saved.getTokenHash())) {
            saved.addAttempt();
            throw new InvalidResetCodeException();
        }

        account.setPasswordHash(passwordEncoder.encode(newPassword));
        accounts.save(account);
        tokens.delete(saved);
        tokens.flush();
        identityProvider.resetPassword(account.getEmail(), newPassword);
    }
}
