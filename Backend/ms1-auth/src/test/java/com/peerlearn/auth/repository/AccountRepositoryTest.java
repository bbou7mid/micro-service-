package com.peerlearn.auth.repository;

import com.peerlearn.auth.entity.Account;
import com.peerlearn.auth.entity.Role;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.PageRequest;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class AccountRepositoryTest {

    @Autowired
    private AccountRepository accountRepository;

    @Test
    void findAndFilterByRole_workCorrectly() {
        accountRepository.save(new Account("kc-1", "a@peerlearn.tn", "Student A", "h1", Role.STUDENT, true));
        accountRepository.save(new Account("kc-2", "b@peerlearn.tn", "Teacher B", "h2", Role.TEACHER, true));
        accountRepository.save(new Account("kc-3", "c@peerlearn.tn", "Student C", "h3", Role.STUDENT, false));

        assertThat(accountRepository.existsByEmailIgnoreCase("A@PEERLEARN.TN")).isTrue();
        assertThat(accountRepository.findByKeycloakId("kc-2")).isPresent();

        var students = accountRepository.findByRole(Role.STUDENT, PageRequest.of(0, 10));
        assertThat(students.getTotalElements()).isEqualTo(2);
    }
}
