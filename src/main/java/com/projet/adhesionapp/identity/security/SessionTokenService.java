package com.projet.adhesionapp.identity.security;

import org.springframework.stereotype.Service;
import java.security.SecureRandom;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.Optional;
import java.util.Map;

/** Single-instance demo sessions. Only token digests are retained in memory. */
@Service
public class SessionTokenService {
    private static final Duration TTL = Duration.ofMinutes(30);
    private static final int CAPACITY = 10000;
    private final SecureRandom random = new SecureRandom();
    private final Map<String, Session> sessions = new HashMap<>();
    private final Clock clock;
    private record Session(Long userId, Instant expiresAt) {}

    public SessionTokenService() { this(Clock.systemUTC()); }
    SessionTokenService(Clock clock) { this.clock = clock; }

    public synchronized String issue(Long userId) {
        if (userId == null) throw new IllegalArgumentException("User ID required");
        Instant now = clock.instant();
        sessions.values().removeIf(s -> !s.expiresAt().isAfter(now));
        if (sessions.size() >= CAPACITY) {
            throw new IllegalStateException("Session capacity reached");
        }
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        sessions.put(digest(token), new Session(userId, now.plus(TTL)));
        return token;
    }

    public synchronized Optional<Long> resolve(String token) {
        if (!validFormat(token)) return Optional.empty();
        String key = digest(token);
        Session session = sessions.get(key);
        if (session == null) return Optional.empty();
        if (!session.expiresAt().isAfter(clock.instant())) {
            sessions.remove(key);
            return Optional.empty();
        }
        return Optional.of(session.userId());
    }

    public synchronized void revoke(String token) {
        if (validFormat(token)) sessions.remove(digest(token));
    }

    public synchronized void revokeAll(Long userId) {
        sessions.values().removeIf(session -> session.userId().equals(userId));
    }

    private static boolean validFormat(String token) {
        return token != null && token.matches("[A-Za-z0-9_-]{43}");
    }

    private static String digest(String token) {
        try {
            return Base64.getEncoder().encodeToString(
                MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.US_ASCII)));
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
