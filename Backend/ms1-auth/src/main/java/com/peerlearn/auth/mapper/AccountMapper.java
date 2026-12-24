package com.peerlearn.auth.mapper;

import com.peerlearn.auth.dto.AccountResponse;
import com.peerlearn.auth.dto.PagedAccountsResponse;
import com.peerlearn.auth.dto.event.AccountRegisteredEvent;
import com.peerlearn.auth.entity.Account;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class AccountMapper {

    public AccountResponse toResponse(Account account) {
        return new AccountResponse(
                account.getId(),
                account.getKeycloakId(),
                account.getEmail(),
                account.getFullName(),
                account.getRole(),
                account.isEnabled(),
                account.getCreatedAt(),
                account.getUpdatedAt()
        );
    }

    public PagedAccountsResponse toPagedResponse(Page<Account> page) {
        return new PagedAccountsResponse(
                page.getContent().stream().map(this::toResponse).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isLast()
        );
    }

    public AccountRegisteredEvent toRegisteredEvent(Account account) {
        return new AccountRegisteredEvent(
                account.getId(),
                account.getKeycloakId(),
                account.getEmail(),
                account.getFullName(),
                account.getRole(),
                account.getCreatedAt() != null ? account.getCreatedAt() : LocalDateTime.now()
        );
    }
}
