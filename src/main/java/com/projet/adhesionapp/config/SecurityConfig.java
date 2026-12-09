package com.projet.adhesionapp.config;

import com.projet.adhesionapp.identity.repo.UserRepository;
import com.projet.adhesionapp.identity.security.BearerSessionFilter;
import com.projet.adhesionapp.identity.security.SessionTokenService;
import com.projet.adhesionapp.identity.security.ResourceOwnership;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, SessionTokenService sessions,
                                                  UserRepository users, ResourceOwnership ownership) throws Exception {
        http.csrf(AbstractHttpConfigurer::disable)
            .cors(Customizer.withDefaults())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .requestCache(AbstractHttpConfigurer::disable)
            .formLogin(AbstractHttpConfigurer::disable)
            .httpBasic(AbstractHttpConfigurer::disable)
            .logout(AbstractHttpConfigurer::disable)
            .exceptionHandling(e -> e
                .authenticationEntryPoint((req,res,ex) -> res.setStatus(401))
                .accessDeniedHandler((req,res,ex) -> res.setStatus(403)))
            .addFilterBefore(new BearerSessionFilter(sessions, users), AnonymousAuthenticationFilter.class)
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/logout").authenticated()
                .requestMatchers(HttpMethod.GET, "/actuator/health", "/demo/index.html", "/demo/demo.css", "/demo/demo.js").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/users").hasRole("ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/users/{id}/activate", "/api/users/{id}/deactivate").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/users/{id}", "/api/users/{id}/status").access(ownAccount("id"))
                .requestMatchers(HttpMethod.PUT, "/api/users/{id}", "/api/users/{id}/consent").access(ownAccount("id"))
                .requestMatchers(HttpMethod.GET, "/api/tests", "/api/tests/{id}", "/api/tests/code/{code}",
                    "/api/questions/{id}", "/api/questions/test/{testId}").authenticated()
                .requestMatchers("/api/tests/**", "/api/questions/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET,
                    "/api/adherence/user/{userId}", "/api/plans/user/{userId}",
                    "/api/predictions/user/{userId}", "/api/sessions/patient/{userId}/history",
                    "/api/profiles/user/{userId}", "/api/profiles/user/{userId}/latest",
                    "/api/recommendations/user/{userId}", "/api/recommendations/user/{userId}/active",
                    "/api/medications/user/{userId}", "/api/medications/user/{userId}/active",
                    "/api/doses/user/{userId}/today", "/api/doses/user/{userId}/date/{date}",
                    "/api/doses/user/{userId}/range", "/api/doses/user/{userId}/stats",
                    "/api/consents/user/{userId}", "/api/treatment-plans/user/{userId}",
                    "/api/treatment-plans/user/{userId}/active",
                    "/api/treatment-plans/tasks/user/{userId}/today",
                    "/api/treatment-plans/tasks/user/{userId}/pending",
                    "/api/treatment-plans/medications/user/{userId}",
                    "/api/treatment-plans/medications/user/{userId}/active",
                    "/api/treatment-plans/medications/user/{userId}/chronic",
                    "/api/treatment-plans/medications/user/{userId}/notifications").access(ownAccount("userId"))
                .requestMatchers(HttpMethod.POST, "/api/adherence/user/{userId}",
                    "/api/consents/user/{userId}/grant", "/api/consents/user/{userId}/revoke",
                    "/api/medications/user/{userId}/generate-schedule").access(ownAccount("userId"))
                .requestMatchers(HttpMethod.DELETE, "/api/predictions/user/{userId}").access(ownAccount("userId"))
                .requestMatchers(HttpMethod.POST, "/api/predictions", "/api/plans",
                    "/api/sessions/start", "/api/medications").authenticated()
                .requestMatchers(HttpMethod.DELETE, "/api/predictions/{id}").access(resource(ownership,"prediction","id"))
                .requestMatchers(HttpMethod.GET, "/api/sessions/{id}/result").access(resource(ownership,"session","id"))
                .requestMatchers(HttpMethod.GET, "/api/profiles/{id}").access(resource(ownership,"profile","id"))
                .requestMatchers(HttpMethod.POST, "/api/recommendations/{id}/complete",
                    "/api/recommendations/{id}/dismiss").access(resource(ownership,"recommendation","id"))
                .requestMatchers(HttpMethod.POST, "/api/doses/{doseId}/action",
                    "/api/doses/{doseId}/take").access(resource(ownership,"dose","doseId"))
                .requestMatchers(HttpMethod.GET, "/api/medications/{medicationId}").access(resource(ownership,"userMedication","medicationId"))
                .requestMatchers(HttpMethod.PUT, "/api/medications/{medicationId}",
                    "/api/medications/{medicationId}/times").access(resource(ownership,"userMedication","medicationId"))
                .requestMatchers(HttpMethod.PATCH, "/api/medications/{medicationId}/toggle-active",
                    "/api/medications/{medicationId}/toggle-reminders").access(resource(ownership,"userMedication","medicationId"))
                .requestMatchers(HttpMethod.DELETE, "/api/medications/{medicationId}").access(resource(ownership,"userMedication","medicationId"))
                .requestMatchers(HttpMethod.GET, "/api/treatment-plans/{id}").access(resource(ownership,"plan","id"))
                .requestMatchers(HttpMethod.PUT, "/api/treatment-plans/{id}").access(resource(ownership,"plan","id"))
                .requestMatchers(HttpMethod.DELETE, "/api/treatment-plans/{id}").access(resource(ownership,"plan","id"))
                .requestMatchers(HttpMethod.GET, "/api/treatment-plans/{planId}/medications").access(resource(ownership,"plan","planId"))
                .requestMatchers(HttpMethod.POST, "/api/treatment-plans/{planId}/medications").access(resource(ownership,"plan","planId"))
                .requestMatchers(HttpMethod.POST, "/api/treatment-plans/tasks/{taskId}/complete").access(resource(ownership,"task","taskId"))
                .requestMatchers(HttpMethod.PUT, "/api/treatment-plans/medications/{medicationId}").access(resource(ownership,"planMedication","medicationId"))
                .requestMatchers(HttpMethod.DELETE, "/api/treatment-plans/medications/{medicationId}").access(resource(ownership,"planMedication","medicationId"))
                .requestMatchers(HttpMethod.POST, "/api/treatment-plans/{planId}/sync-medications").access(resource(ownership,"plan","planId"))
                .requestMatchers(HttpMethod.POST, "/api/ai/demo/EXPLAIN_SCORE",
                    "/api/ai/demo/COMPARE_MODELS").authenticated()
                // Unreviewed resources and external AI endpoints remain closed.
                .anyRequest().denyAll());
        return http.build();
    }

    private AuthorizationManager<RequestAuthorizationContext> ownAccount(String variable) {
        return (authentication, request) -> {
            var auth = authentication.get();
            boolean allowed = auth != null && auth.isAuthenticated() &&
                request.getVariables().getOrDefault(variable, "").equals(auth.getName());
            return new AuthorizationDecision(allowed);
        };
    }

    private AuthorizationManager<RequestAuthorizationContext> resource(ResourceOwnership ownership, String type, String variable) {
        return (authentication, request) -> {
            try {
                Long id = Long.valueOf(request.getVariables().getOrDefault(variable, ""));
                return new AuthorizationDecision(ownership.owns(authentication.get(), type, id));
            } catch (NumberFormatException e) {
                return new AuthorizationDecision(false);
            }
        };
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
