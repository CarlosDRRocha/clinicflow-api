package com.dimitrimonteiro.clinicflow.auth;

import com.dimitrimonteiro.clinicflow.config.JwtProperties;
import com.dimitrimonteiro.clinicflow.user.AppUser;
import com.dimitrimonteiro.clinicflow.user.Role;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    private final SecretKey signingKey;
    private final Duration expiration;

    public JwtService(JwtProperties properties) {
        this.signingKey = Keys.hmacShaKeyFor(properties.secret().getBytes(StandardCharsets.UTF_8));
        this.expiration = properties.expiration();
    }

    public String issueToken(AppUser user) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(user.getEmail())
                .claim("uid", user.getId().toString())
                .claim("tenantId", user.getTenantId().toString())
                .claim("role", user.getRole().name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(expiration)))
                .signWith(signingKey)
                .compact();
    }

    public AuthenticatedUser parse(String token) {
        Claims claims =
                Jwts.parser().verifyWith(signingKey).build().parseSignedClaims(token).getPayload();
        return new AuthenticatedUser(
                UUID.fromString(claims.get("uid", String.class)),
                UUID.fromString(claims.get("tenantId", String.class)),
                claims.getSubject(),
                Role.valueOf(claims.get("role", String.class)));
    }

    public Duration expiration() {
        return expiration;
    }
}
