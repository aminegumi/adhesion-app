package com.projet.adhesionapp.config;

import com.projet.adhesionapp.identity.domain.User;
import com.projet.adhesionapp.identity.repo.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/** Optional, explicitly configured bootstrap for a fresh local demo database. */
@Component
@RequiredArgsConstructor
@Slf4j
public class AdminInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.bootstrap-admin.email:}")
    private String adminEmail = "";

    @Value("${app.bootstrap-admin.password:}")
    private String adminPassword = "";

    @Override
    public void run(String... args) {
        if (adminEmail.isBlank() && adminPassword.isBlank()) {
            return;
        }
        if (adminEmail.isBlank() || adminPassword.length() < 12 ||
                adminPassword.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException("Configure bootstrap email and a password of at least 12 characters and at most 72 UTF-8 bytes.");
        }

        // Never promote an existing user or reset an existing password at startup.
        if (userRepository.findByEmail(adminEmail).isPresent()) {
            log.warn("Bootstrap admin account already exists; no changes made.");
            return;
        }

        User admin = User.builder()
                .email(adminEmail)
                .passwordHash(passwordEncoder.encode(adminPassword))
                .displayName("Demo Administrator")
                .birthDate(LocalDate.of(1990, 1, 1))
                .gender("Unspecified")
                .role("ADMIN")
                .consentGiven(false)
                .active(true)
                .onboardingCompleted(true)
                .build();
        userRepository.save(admin);
        log.info("Configured demo admin account created.");
    }
}
