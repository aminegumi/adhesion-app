package com.projet.adhesionapp.config;

import com.projet.adhesionapp.identity.repo.UserRepository;
import com.projet.adhesionapp.identity.security.BearerSessionFilter;
import com.projet.adhesionapp.identity.security.SessionTokenService;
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
                                                  UserRepository users) throws Exception {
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
                .requestMatchers(HttpMethod.GET, "/actuator/health").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/users").hasRole("ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/users/{id}/activate", "/api/users/{id}/deactivate").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/users/{id}", "/api/users/{id}/status").access(ownAccount())
                .requestMatchers(HttpMethod.PUT, "/api/users/{id}", "/api/users/{id}/consent").access(ownAccount())
                .requestMatchers(HttpMethod.GET, "/api/tests", "/api/tests/{id}", "/api/tests/code/{code}",
                    "/api/questions/{id}", "/api/questions/test/{testId}").authenticated()
                .requestMatchers("/api/tests/**", "/api/questions/**").hasRole("ADMIN")
                // Unreviewed resources and external AI endpoints remain closed.
                .anyRequest().denyAll());
        return http.build();
    }

    private AuthorizationManager<RequestAuthorizationContext> ownAccount() {
        return (authentication, request) -> {
            var auth = authentication.get();
            boolean allowed = auth != null && auth.isAuthenticated() &&
                request.getVariables().getOrDefault("id", "").equals(auth.getName());
            return new AuthorizationDecision(allowed);
        };
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
