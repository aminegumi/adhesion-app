package com.projet.adhesionapp.identity.security;

import com.projet.adhesionapp.identity.repo.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.util.List;

public final class BearerSessionFilter extends OncePerRequestFilter {
    private final SessionTokenService sessions;
    private final UserRepository users;

    public BearerSessionFilter(SessionTokenService sessions, UserRepository users) {
        this.sessions = sessions;
        this.users = users;
    }

    public static String readToken(String header) {
        return header != null && header.startsWith("Bearer ") ? header.substring(7) : null;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String token = readToken(request.getHeader("Authorization"));
        sessions.resolve(token).flatMap(users::findById)
            .filter(user -> Boolean.TRUE.equals(user.getActive()))
            .filter(user -> "USER".equals(user.getRole()) || "ADMIN".equals(user.getRole()))
            .ifPresent(user -> {
                var context = SecurityContextHolder.createEmptyContext();
                context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                    user.getId().toString(), null,
                    List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole()))));
                SecurityContextHolder.setContext(context);
            });
        chain.doFilter(request, response);
    }
}
