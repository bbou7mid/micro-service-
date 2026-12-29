package com.peerlearn.auth.repository;

import com.peerlearn.auth.entity.PasswordResetToken;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {

    /** Verrouille la ligne : les essais envoyes en meme temps sont tous comptes. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<PasswordResetToken> findByAccountId(Long accountId);

    @Transactional
    void deleteByTokenHash(String tokenHash);
}
