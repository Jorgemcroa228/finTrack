package com.fintrack.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

import com.fintrack.TestData;
import com.fintrack.config.JwtConfig;
import com.fintrack.user.Role;
import com.fintrack.user.User;

class TokenServiceTest {

    private static final String SECRET = "a-secret-of-at-least-32-characters-long!";

    private final JwtConfig config = new JwtConfig(SECRET);
    private final JwtDecoder decoder = config.jwtDecoder();
    private final User user = TestData.user(7L, "ana@mail.com", "password1", Role.ADMIN);

    @Test
    void tokenContainsSubjectNameRoleAndExpiration() {
        TokenService service = new TokenService(config.jwtEncoder(), 60);

        Jwt jwt = decoder.decode(service.issue(user));

        assertThat(jwt.getSubject()).isEqualTo("7");
        assertThat(jwt.getClaimAsString("name")).isEqualTo("User 7");
        assertThat(jwt.getClaimAsString("role")).isEqualTo("ADMIN");
        assertThat(jwt.getExpiresAt()).isAfter(Instant.now().plus(Duration.ofMinutes(59)));
    }

    @Test
    void expiredTokenIsRejected() {
        Clock twoHoursAgo = Clock.fixed(Instant.now().minus(Duration.ofHours(2)), ZoneOffset.UTC);
        TokenService service = new TokenService(config.jwtEncoder(), 60, twoHoursAgo);

        String token = service.issue(user);

        assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void tokenSignedWithAnotherSecretIsRejected() {
        JwtConfig other = new JwtConfig("another-secret-of-at-least-32-characters");
        String token = new TokenService(other.jwtEncoder(), 60).issue(user);

        assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void shortSecretFailsFast() {
        assertThatThrownBy(() -> new JwtConfig("too-short")).isInstanceOf(IllegalStateException.class);
    }
}
