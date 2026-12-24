package com.peerlearn.auth.repository;

import com.peerlearn.auth.entity.Account;
import com.peerlearn.auth.entity.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, Long> {

    Optional<Account> findByEmailIgnoreCase(String email);

    Optional<Account> findByKeycloakId(String keycloakId);

    boolean existsByEmailIgnoreCase(String email);

    Page<Account> findByRole(Role role, Pageable pageable);
}
