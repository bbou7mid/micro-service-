package com.peerlearn.auth.service;

import com.peerlearn.auth.dto.*;
import com.peerlearn.auth.entity.Account;
import com.peerlearn.auth.entity.Role;
import com.peerlearn.auth.exception.AccessDeniedException;
import com.peerlearn.auth.exception.*;
import com.peerlearn.auth.idp.AuthTokens;
import com.peerlearn.auth.idp.IdentityProviderClient;
import com.peerlearn.auth.mapper.AccountMapper;
import com.peerlearn.auth.messaging.AccountEventPublisher;
import com.peerlearn.auth.repository.AccountRepository;
import com.peerlearn.auth.security.CurrentUserProvider;
import com.peerlearn.auth.security.RoleGuard;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Optional;

@Service
public class AuthService {

    private final AccountRepository accountRepository;
    private final AccountMapper accountMapper;
    private final PasswordEncoder passwordEncoder;
    private final IdentityProviderClient identityProviderClient;
    private final AccountEventPublisher eventPublisher;

    public AuthService(
            AccountRepository accountRepository,
            AccountMapper accountMapper,
            PasswordEncoder passwordEncoder,
            IdentityProviderClient identityProviderClient,
            AccountEventPublisher eventPublisher
    ) {
        this.accountRepository = accountRepository;
        this.accountMapper = accountMapper;
        this.passwordEncoder = passwordEncoder;
        this.identityProviderClient = identityProviderClient;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public AccountResponse register(RegisterRequest request) {
        if (request.role() == Role.ADMIN) {
            // sinon n'importe qui deviendrait administrateur ; seul un ADMIN donne ce role (PUT /accounts/{id}/role)
            throw new AccessDeniedException("An ADMIN account cannot be created by registration");
        }
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (accountRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("An account with email '" + normalizedEmail + "' already exists");
        }

        Role role = request.role() != null ? request.role() : Role.STUDENT;
        String fullName = request.fullName() != null && !request.fullName().isBlank()
                ? request.fullName().trim()
                : null;

        String keycloakId = identityProviderClient.createUser(normalizedEmail, request.password(), fullName, role);
        String passwordHash = passwordEncoder.encode(request.password());

        Account account = new Account(keycloakId, normalizedEmail, fullName, passwordHash, role, true);
        Account saved;
        try {
            saved = accountRepository.save(account);
            identityProviderClient.linkAccount(keycloakId, saved.getId());
        } catch (RuntimeException e) {
            identityProviderClient.deleteUser(keycloakId);
            throw e;
        }

        eventPublisher.publishAccountRegistered(accountMapper.toRegisteredEvent(saved));
        return accountMapper.toResponse(saved);
    }

    @Transactional
    public LoginResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        Account account = accountRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new InvalidCredentialsException("Invalid email or password"));

        if (!account.isEnabled()) {
            if (account.getPasswordHash() != null
                    && !passwordEncoder.matches(request.password(), account.getPasswordHash())) {
                throw new InvalidCredentialsException("Invalid email or password");
            }
            throw new AccountDisabledException("Account is disabled. Contact an administrator.");
        }

        AuthTokens tokens = identityProviderClient.authenticate(account, request.password());
        if (tokens.subject() != null && !tokens.subject().equals(account.getKeycloakId())) {
            account.setKeycloakId(tokens.subject());
            accountRepository.save(account);
        }
        return new LoginResponse(
                tokens.accessToken(),
                tokens.refreshToken(),
                tokens.tokenType(),
                tokens.expiresIn(),
                accountMapper.toResponse(account)
        );
    }

    @Transactional(readOnly = true)
    public AccountResponse getCurrentAccount(CurrentUserProvider currentUser) {
        RoleGuard.requireAuthenticated(currentUser);

        Optional<Account> found = Optional.empty();
        if (currentUser.getUserId() != null) {
            found = accountRepository.findById(currentUser.getUserId());
        }
        if (found.isEmpty() && currentUser.getKeycloakId() != null) {
            found = accountRepository.findByKeycloakId(currentUser.getKeycloakId());
        }
        if (found.isEmpty() && currentUser.getEmail() != null) {
            found = accountRepository.findByEmailIgnoreCase(currentUser.getEmail());
        }

        Account account = found.orElseThrow(() -> new UnauthorizedException("Authenticated account not found"));
        if (!account.isEnabled()) {
            throw new AccountDisabledException("Account is disabled");
        }
        return accountMapper.toResponse(account);
    }

    @Transactional(readOnly = true)
    public PagedAccountsResponse listAccounts(Role role, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));
        Page<Account> result = (role != null)
                ? accountRepository.findByRole(role, pageable)
                : accountRepository.findAll(pageable);
        return accountMapper.toPagedResponse(result);
    }

    @Transactional
    public AccountResponse updateRole(Long id, Role newRole) {
        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found with id=" + id));

        Role oldRole = account.getRole();
        if (oldRole != newRole) {
            identityProviderClient.updateUserRole(account.getKeycloakId(), oldRole, newRole);
            account.setRole(newRole);
            account = accountRepository.save(account);
        }
        return accountMapper.toResponse(account);
    }

    @Transactional
    public AccountResponse updateStatus(Long id, boolean enabled) {
        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found with id=" + id));

        if (account.isEnabled() != enabled) {
            identityProviderClient.updateUserStatus(account.getKeycloakId(), enabled);
            account.setEnabled(enabled);
            account = accountRepository.save(account);
        }
        return accountMapper.toResponse(account);
    }
}
