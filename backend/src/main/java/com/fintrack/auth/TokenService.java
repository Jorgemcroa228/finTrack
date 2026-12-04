package com.fintrack.auth;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import com.fintrack.user.User;

@Service
public class TokenService {

    public static final String ISSUER = "fintrack";

    private final JwtEncoder encoder;
    private final Duration expiration;
    private final Clock clock;

    @Autowired
    public TokenService(JwtEncoder encoder, @Value("${app.jwt.expiration-minutes:60}") long expirationMinutes) {
        this(encoder, expirationMinutes, Clock.systemUTC());
    }

    TokenService(JwtEncoder encoder, long expirationMinutes, Clock clock) {
        this.encoder = encoder;
        this.expiration = Duration.ofMinutes(expirationMinutes);
        this.clock = clock;
    }

    public String issue(User user) {
        Instant now = clock.instant();
        JwtClaimsSet claims = JwtClaimsSet.builder()
            .issuer(ISSUER)
            .subject(String.valueOf(user.getId()))
            .claim("name", user.getName())
            .claim("role", user.getRole().name())
            .issuedAt(now)
            .expiresAt(now.plus(expiration))
            .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
