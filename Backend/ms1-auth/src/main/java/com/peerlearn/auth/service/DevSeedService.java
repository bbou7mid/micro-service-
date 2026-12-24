package com.peerlearn.auth.service;

import com.peerlearn.auth.entity.Account;
import com.peerlearn.auth.entity.Role;
import com.peerlearn.auth.repository.AccountRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class DevSeedService implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DevSeedService.class);

    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;
    private final boolean seedEnabled;

    public DevSeedService(
            AccountRepository accountRepository,
            PasswordEncoder passwordEncoder,
            @Value("${auth.seed.enabled:false}") boolean seedEnabled
    ) {
        this.accountRepository = accountRepository;
        this.passwordEncoder = passwordEncoder;
        this.seedEnabled = seedEnabled;
    }

    @Override
    public void run(String... args) {
        if (seedEnabled && accountRepository.count() == 0) {
            Map<String, Object> summary = seedIfEmpty();
            log.info("Startup dev seed completed: {}", summary);
        }
    }

    @Transactional
    public Map<String, Object> seedIfEmpty() {
        if (accountRepository.count() > 0) {
            return Map.of("seeded", false, "accountsCount", accountRepository.count(), "message", "Database already contains accounts");
        }

        List<Account> demoAccounts = List.of(
                new Account(UUID.randomUUID().toString(), "admin@peerlearn.tn", "Malek Nasri",
                        passwordEncoder.encode("admin123"), Role.ADMIN, true),
                new Account(UUID.randomUUID().toString(), "teacher@peerlearn.tn", "Prof. Salma Gharbi",
                        passwordEncoder.encode("teacher123"), Role.TEACHER, true),
                new Account(UUID.randomUUID().toString(), "student1@peerlearn.tn", "Yasmine Ben Ali",
                        passwordEncoder.encode("student123"), Role.STUDENT, true),
                new Account(UUID.randomUUID().toString(), "student2@peerlearn.tn", "Karim Trabelsi",
                        passwordEncoder.encode("student123"), Role.STUDENT, true),
                new Account(UUID.randomUUID().toString(), "disabled@peerlearn.tn", "Compte Desactive",
                        passwordEncoder.encode("student123"), Role.STUDENT, false)
        );

        accountRepository.saveAll(demoAccounts);
        return Map.of("seeded", true, "accountsSeeded", demoAccounts.size());
    }

    @Transactional
    public void resetAll() {
        accountRepository.deleteAll();
    }
}
