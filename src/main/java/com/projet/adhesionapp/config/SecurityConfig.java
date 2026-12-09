package com.projet.adhesionapp.config;

import com.projet.adhesionapp.identity.repo.UserRepository;
import com.projet.adhesionapp.identity.security.BearerSessionFilter;
import com.projet.adhesionapp.identity.security.SessionTokenService;
import com.projet.adhesionapp.identity.security.ResourceOwnership;
import com.projet.adhesionapp.identity.security.RoutePolicy;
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
            .authorizeHttpRequests(auth -> {
                auth.requestMatchers(HttpMethod.GET, "/actuator/health", "/demo/index.html", "/demo/demo.css", "/demo/demo.js").permitAll();
                for (RoutePolicy.Route route : RoutePolicy.ROUTES) {
                    var matcher = auth.requestMatchers(route.method(), route.path());
                    switch (route.access()) {
                        case PUBLIC -> matcher.permitAll();
                        case AUTH, BODY_OWNER -> matcher.authenticated();
                        case ADMIN -> matcher.hasRole("ADMIN");
                        case OWNER -> matcher.access(ownAccount(route.variable()));
                        case RESOURCE -> matcher.access(resource(ownership, route.resource(), route.variable()));
                        case RETIRED -> matcher.denyAll();
                    }
                }
                auth.anyRequest().denyAll();
            });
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
