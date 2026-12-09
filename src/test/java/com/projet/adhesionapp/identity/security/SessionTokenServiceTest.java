package com.projet.adhesionapp.identity.security;

import org.junit.jupiter.api.Test;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;

class SessionTokenServiceTest {
    private static class MutableClock extends Clock {
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        public ZoneId getZone() { return ZoneOffset.UTC; }
        public Clock withZone(ZoneId zone) { return this; }
        public Instant instant() { return now; }
    }

    @Test void distinctTokensResolveAndRevokeIndependently() {
        var service = new SessionTokenService();
        String a = service.issue(1L), b = service.issue(2L);
        assertNotEquals(a, b);
        assertEquals(1L, service.resolve(a).orElseThrow());
        assertEquals(2L, service.resolve(b).orElseThrow());
        service.revoke(a);
        assertTrue(service.resolve(a).isEmpty());
        assertTrue(service.resolve(b).isPresent());
        assertTrue(service.resolve("fabricated").isEmpty());
    }

    @Test void tokenExpiresAtThirtyMinutes() {
        var clock = new MutableClock();
        var service = new SessionTokenService(clock);
        String token = service.issue(1L);
        clock.now = clock.now.plusSeconds(1799);
        assertTrue(service.resolve(token).isPresent());
        clock.now = clock.now.plusSeconds(1);
        assertTrue(service.resolve(token).isEmpty());
    }
}
