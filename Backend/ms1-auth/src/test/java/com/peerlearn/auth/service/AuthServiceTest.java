package com.peerlearn.auth.service;

import com.peerlearn.auth.dto.*;
import com.peerlearn.auth.dto.event.AccountRegisteredEvent;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private IdentityProviderClient identityProviderClient;

    @Mock
    private AccountEventPublisher eventPublisher;

    private PasswordEncoder passwordEncoder;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        authService = new AuthService(
                accountRepository,
                new AccountMapper(),
                passwordEncoder,
                identityProviderClient,
                eventPublisher
        );
    }

    @Test
    void register_createsAccountAndPublishesEvent() {
        var req = new RegisterRequest("  Yasmine@Esprit.tn ", "secret123", "Yasmine Ben Ali", null);
        when(accountRepository.existsByEmailIgnoreCase("yasmine@esprit.tn")).thenReturn(false);
        when(identityProviderClient.createUser("yasmine@esprit.tn", "secret123", "Yasmine Ben Ali", Role.STUDENT))
                .thenReturn("kc-uuid-1");
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> {
            Account a = inv.getArgument(0);
            a.setId(1L);
            return a;
        });

        AccountResponse resp = authService.register(req);

        assertThat(resp.id()).isEqualTo(1L);
        assertThat(resp.email()).isEqualTo("yasmine@esprit.tn");
        assertThat(resp.role()).isEqualTo(Role.STUDENT);
        assertThat(resp.enabled()).isTrue();

        ArgumentCaptor<AccountRegisteredEvent> eventCaptor = ArgumentCaptor.forClass(AccountRegisteredEvent.class);
        verify(eventPublisher).publishAccountRegistered(eventCaptor.capture());
        assertThat(eventCaptor.getValue().accountId()).isEqualTo(1L);
        assertThat(eventCaptor.getValue().keycloakId()).isEqualTo("kc-uuid-1");
        assertThat(eventCaptor.getValue().role()).isEqualTo(Role.STUDENT);
    }

    @Test
    void register_refusesAdminRole() {
        assertThatThrownBy(() -> authService.register(new RegisterRequest("x@esprit.tn", "secret123", null, Role.ADMIN)))
                .isInstanceOf(AccessDeniedException.class);

        verify(accountRepository, never()).save(any());
    }

    @Test
    void register_throwsConflictWhenEmailExists() {
        when(accountRepository.existsByEmailIgnoreCase("dup@esprit.tn")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(new RegisterRequest("dup@esprit.tn", "secret123", null, Role.STUDENT)))
                .isInstanceOf(ConflictException.class);

        verify(accountRepository, never()).save(any());
        verify(eventPublisher, never()).publishAccountRegistered(any());
    }

    @Test
    void login_returnsTokensForEnabledAccount() {
        Account account = new Account("kc-1", "s@peerlearn.tn", "Student", passwordEncoder.encode("pass123"), Role.STUDENT, true);
        account.setId(10L);
        when(accountRepository.findByEmailIgnoreCase("s@peerlearn.tn")).thenReturn(Optional.of(account));
        when(identityProviderClient.authenticate(account, "pass123"))
                .thenReturn(new AuthTokens("jwt-token", null, "Bearer", 3600));

        LoginResponse resp = authService.login(new LoginRequest("s@peerlearn.tn", "pass123"));

        assertThat(resp.accessToken()).isEqualTo("jwt-token");
        assertThat(resp.tokenType()).isEqualTo("Bearer");
        assertThat(resp.account().id()).isEqualTo(10L);
    }

    @Test
    void login_throwsAccountDisabledWhenAccountIsDisabledWithValidPassword() {
        Account account = new Account("kc-2", "off@peerlearn.tn", "Off", passwordEncoder.encode("pass123"), Role.STUDENT, false);
        account.setId(11L);
        when(accountRepository.findByEmailIgnoreCase("off@peerlearn.tn")).thenReturn(Optional.of(account));

        assertThatThrownBy(() -> authService.login(new LoginRequest("off@peerlearn.tn", "pass123")))
                .isInstanceOf(AccountDisabledException.class);
    }

    @Test
    void login_throwsInvalidCredentialsWhenPasswordWrongOnDisabledAccount() {
        Account account = new Account("kc-2", "off@peerlearn.tn", "Off", passwordEncoder.encode("pass123"), Role.STUDENT, false);
        when(accountRepository.findByEmailIgnoreCase("off@peerlearn.tn")).thenReturn(Optional.of(account));

        assertThatThrownBy(() -> authService.login(new LoginRequest("off@peerlearn.tn", "wrongpass")))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void updateRole_and_updateStatus_syncWithIdpAndThrowNotFound() {
        Account account = new Account("kc-3", "u@peerlearn.tn", "User", "hash", Role.STUDENT, true);
        account.setId(3L);
        when(accountRepository.findById(3L)).thenReturn(Optional.of(account));
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        AccountResponse roleUpdated = authService.updateRole(3L, Role.TEACHER);
        assertThat(roleUpdated.role()).isEqualTo(Role.TEACHER);
        verify(identityProviderClient).updateUserRole("kc-3", Role.STUDENT, Role.TEACHER);

        AccountResponse statusUpdated = authService.updateStatus(3L, false);
        assertThat(statusUpdated.enabled()).isFalse();
        verify(identityProviderClient).updateUserStatus("kc-3", false);

        when(accountRepository.findById(999L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> authService.updateRole(999L, Role.ADMIN))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void listAccounts_filtersByRoleAndPaginates() {
        Account a = new Account("kc-1", "a@peerlearn.tn", "A", "h", Role.TEACHER, true);
        a.setId(1L);
        when(accountRepository.findByRole(eq(Role.TEACHER), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(a)));

        PagedAccountsResponse page = authService.listAccounts(Role.TEACHER, 0, 10);
        assertThat(page.totalElements()).isEqualTo(1);
        assertThat(page.content().get(0).role()).isEqualTo(Role.TEACHER);
    }

    @Test
    void getCurrentAccount_requiresAuthentication() {
        CurrentUserProvider anon = new CurrentUserProvider() {
            @Override public Long getUserId() { return null; }
            @Override public String getKeycloakId() { return null; }
            @Override public String getEmail() { return null; }
            @Override public String getRole() { return null; }
        };

        assertThatThrownBy(() -> authService.getCurrentAccount(anon))
                .isInstanceOf(UnauthorizedException.class);
    }
}
