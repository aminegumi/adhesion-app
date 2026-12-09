package com.projet.adhesionapp.config;

import com.projet.adhesionapp.identity.domain.User;
import com.projet.adhesionapp.identity.repo.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminInitializerTest {
    @Mock UserRepository userRepository;
    @Mock PasswordEncoder passwordEncoder;
    @InjectMocks AdminInitializer adminInitializer;

    private void configure(String email, String password) {
        ReflectionTestUtils.setField(adminInitializer, "adminEmail", email);
        ReflectionTestUtils.setField(adminInitializer, "adminPassword", password);
    }

    @Test
    void doesNothingWithoutExplicitConfiguration() {
        adminInitializer.run();
        verifyNoInteractions(userRepository, passwordEncoder);
    }

    @Test
    void rejectsIncompleteOrWeakConfiguration() {
        configure("demo@example.invalid", "short");
        assertThrows(IllegalStateException.class, () -> adminInitializer.run());
        verifyNoInteractions(userRepository, passwordEncoder);
    }

    @Test
    void createsConfiguredAdminWithHashedPassword() {
        configure("demo@example.invalid", "test-only-password");
        when(userRepository.findByEmail("demo@example.invalid")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("test-only-password")).thenReturn("synthetic-hash");
        adminInitializer.run();
        verify(userRepository).save(argThat(user ->
            "demo@example.invalid".equals(user.getEmail()) &&
            "ADMIN".equals(user.getRole()) &&
            "synthetic-hash".equals(user.getPasswordHash()) &&
            Boolean.FALSE.equals(user.getConsentGiven())));
    }

    @Test
    void doesNotPromoteOrResetAnExistingUser() {
        configure("demo@example.invalid", "test-only-password");
        User existing = User.builder().email("demo@example.invalid").role("USER").passwordHash("old-hash").build();
        when(userRepository.findByEmail(existing.getEmail())).thenReturn(Optional.of(existing));
        adminInitializer.run();
        verify(userRepository, never()).save(any(User.class));
        verifyNoInteractions(passwordEncoder);
        assertEquals("USER", existing.getRole());
        assertEquals("old-hash", existing.getPasswordHash());
    }

    @Test
    void passwordHashIsNeverSerialized() throws Exception {
        User user = User.builder().email("demo@example.invalid").passwordHash("synthetic-hash").build();
        String json = new ObjectMapper().writeValueAsString(user);
        assertFalse(json.contains("passwordHash"));
        assertFalse(json.contains("synthetic-hash"));
    }
}
