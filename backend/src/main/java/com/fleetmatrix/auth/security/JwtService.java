package com.fleetmatrix.auth.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.crypto.SecretKey;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class JwtService {

    private static final Pattern DURATION = Pattern.compile("^(\\d+)(ms|s|m|h|d)$");

    @Value("${fleetmatrix.security.jwt.secret}")
    private String secret;

    @Value("${fleetmatrix.security.jwt.access-token-ttl}")
    private String accessTokenTtl;

    @Value("${fleetmatrix.security.jwt.refresh-token-ttl}")
    private String refreshTokenTtl;

    @Value("${fleetmatrix.security.jwt.issuer}")
    private String issuer;

    private SecretKey signingKey;

    @PostConstruct
    void initialize() {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("JWT_SECRET must contain at least 32 bytes");
        }
        signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public String generateAccessToken(UUID tenantId, String subject, Collection<String> roles) {
        Instant now = Instant.now();
        return Jwts.builder()
                .issuer(issuer)
                .subject(subject)
                .id(UUID.randomUUID().toString())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(parseDuration(accessTokenTtl))))
                .claim("tenantId", tenantId.toString())
                .claim("roles", List.copyOf(roles))
                .claim("tokenType", "access")
                .signWith(signingKey)
                .compact();
    }

    public String generateRefreshToken(UUID tenantId, String subject) {
        Instant now = Instant.now();
        return Jwts.builder()
                .issuer(issuer)
                .subject(subject)
                .id(UUID.randomUUID().toString())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(parseDuration(refreshTokenTtl))))
                .claim("tenantId", tenantId.toString())
                .claim("tokenType", "refresh")
                .signWith(signingKey)
                .compact();
    }

    public TokenClaims parse(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        @SuppressWarnings("unchecked")
        List<String> roles = claims.get("roles", List.class) == null
                ? List.of()
                : (List<String>) claims.get("roles", List.class);
        return new TokenClaims(
                UUID.fromString(claims.get("tenantId", String.class)),
                claims.getSubject(),
                roles,
                claims.get("tokenType", String.class));
    }

    public long getAccessTokenTtlSeconds() {
        return parseDuration(accessTokenTtl).getSeconds();
    }

    private Duration parseDuration(String value) {
        Matcher matcher = DURATION.matcher(value);
        if (!matcher.matches()) {
            throw new IllegalArgumentException("Invalid JWT TTL: " + value);
        }
        long amount = Long.parseLong(matcher.group(1));
        return switch (matcher.group(2)) {
            case "ms" -> Duration.ofMillis(amount);
            case "s" -> Duration.ofSeconds(amount);
            case "m" -> Duration.ofMinutes(amount);
            case "h" -> Duration.ofHours(amount);
            case "d" -> Duration.ofDays(amount);
            default -> throw new IllegalArgumentException("Unsupported JWT TTL unit: " + value);
        };
    }

    public record TokenClaims(UUID tenantId, String subject, List<String> roles, String tokenType) {
    }
}
