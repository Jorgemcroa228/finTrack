package com.fintrack.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

class PasswordEncoderTest {

    private final PasswordEncoder encoder = new SecurityConfig().passwordEncoder();

    @Test
    void hashIsNotThePlainPassword() {
        assertThat(encoder.encode("secret123")).isNotEqualTo("secret123");
    }

    @Test
    void samePasswordProducesDifferentHashes() {
        assertThat(encoder.encode("secret123")).isNotEqualTo(encoder.encode("secret123"));
    }

    @Test
    void matchesOnlyTheOriginalPassword() {
        String hash = encoder.encode("secret123");
        assertThat(encoder.matches("secret123", hash)).isTrue();
        assertThat(encoder.matches("wrong", hash)).isFalse();
    }
}
