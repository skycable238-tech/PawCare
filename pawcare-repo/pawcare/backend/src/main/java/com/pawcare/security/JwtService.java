package com.pawcare.security;

import com.pawcare.user.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    public record Session(String userId, long tokenVersion) { }

    private final SecretKey key;
    private final Duration lifetime;

    public JwtService(@Value("${pawcare.jwt.secret}") String secret,
                      @Value("${pawcare.jwt.expiry-minutes:60}") long minutes) {
        if (secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("PAWCARE_JWT_SECRET must be at least 32 characters.");
        }
        if (minutes < 1 || minutes > 60) {
            throw new IllegalStateException("Token lifetime must be 1 to 60 minutes (NFR-005).");
        }
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.lifetime = Duration.ofMinutes(minutes);
    }

    public String issue(User user) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(user.userId())
                .claim("ver", user.tokenVersion())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(lifetime)))
                .signWith(key)
                .compact();
    }

    public Optional<Session> read(String token) {
        try {
            Claims claims = Jwts.parser().verifyWith(key).build()
                    .parseSignedClaims(token).getPayload();
            Number version = claims.get("ver", Number.class);
            if (version == null || claims.getSubject() == null) {
                return Optional.empty();
            }
            return Optional.of(new Session(claims.getSubject(), version.longValue()));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    public Duration lifetime() {
        return lifetime;
    }
}
