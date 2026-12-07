package com.example.shipment.security;

import com.example.shipment.config.AppProperties;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private static final String SECRET = "test-secret-key-that-is-at-least-32-characters";
    private static final Instant NOW = Instant.parse("2026-12-07T06:00:00Z");

    private static JwtService service(String secret, Clock clock) {
        AppProperties props = new AppProperties(
                new AppProperties.Jwt(secret, Duration.ofHours(2)),
                new AppProperties.Seed(false, false, null, null),
                new AppProperties.ShipmentRules(Duration.ofHours(24), 100, "Asia/Kolkata", 1000));
        return new JwtService(props, clock);
    }

    @Test
    void roundTripsTheEmail() {
        JwtService jwt = service(SECRET, Clock.fixed(NOW, ZoneOffset.UTC));
        String token = jwt.generate("admin@example.com", "ADMIN");
        assertThat(jwt.extractEmail(token)).contains("admin@example.com");
        assertThat(jwt.getExpirationSeconds()).isEqualTo(7200);
    }

    @Test
    void rejectsExpiredTokens() {
        String token = service(SECRET, Clock.fixed(NOW, ZoneOffset.UTC)).generate("a@example.com", "ADMIN");
        JwtService later = service(SECRET, Clock.fixed(NOW.plus(Duration.ofHours(3)), ZoneOffset.UTC));
        assertThat(later.extractEmail(token)).isEmpty();
    }

    @Test
    void rejectsTokensSignedWithAnotherKeyAndGarbage() {
        String token = service(SECRET, Clock.fixed(NOW, ZoneOffset.UTC)).generate("a@example.com", "ADMIN");
        JwtService other = service("another-secret-key-that-is-also-32-chars-long", Clock.fixed(NOW, ZoneOffset.UTC));
        assertThat(other.extractEmail(token)).isEmpty();
        assertThat(other.extractEmail("not-a-jwt")).isEmpty();
        assertThat(other.extractEmail("")).isEmpty();
    }
}
