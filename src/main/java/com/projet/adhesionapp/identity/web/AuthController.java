package com.projet.adhesionapp.identity.web;


import com.projet.adhesionapp.identity.domain.User;
import com.projet.adhesionapp.identity.service.UserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import com.projet.adhesionapp.identity.security.SessionTokenService;
import com.projet.adhesionapp.identity.security.BearerSessionFilter;
import com.projet.adhesionapp.common.exception.BadRequestException;
import com.projet.adhesionapp.common.exception.NotFoundException;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;

/**
 * Endpoints d'inscription et de connexion.
 * Sessions opaques temporaires, vérifiées par le serveur.
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;
    private final SessionTokenService sessions;

    @PostMapping("/register")
    public User register(@Valid @RequestBody RegisterRequest request) {
        return userService.register(
                request.getEmail(),
                request.getPassword(),
                request.getDisplayName(),
                request.getBirthDate(),
                request.getGender(),
                request.getConsentGiven() != null ? request.getConsentGiven() : false
        );
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        User user;
        try {
            user = userService.authenticate(request.getEmail(), request.getPassword());
        } catch (BadRequestException | NotFoundException ex) {
            throw new BadCredentialsException("Invalid credentials");
        }
        if (!Boolean.TRUE.equals(user.getActive())) {
            throw new BadCredentialsException("Invalid credentials");
        }
        return new LoginResponse(sessions.issue(user.getId()), user);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestHeader("Authorization") String authorization) {
        sessions.revoke(BearerSessionFilter.readToken(authorization));
        return ResponseEntity.noContent().build();
    }

    // DTOs internes pour les requêtes / réponses

    @Data
    public static class RegisterRequest {
        @Email
        @NotBlank
        private String email;

        @NotBlank
        private String password;

        @NotBlank
        private String displayName;

        @NotNull
        private LocalDate birthDate;

        @NotBlank
        private String gender;

        private Boolean consentGiven;
    }

    @Data
    public static class LoginRequest {
        @Email
        @NotBlank
        private String email;

        @NotBlank
        private String password;
    }

    public record LoginResponse(String token, User user) { }
}
