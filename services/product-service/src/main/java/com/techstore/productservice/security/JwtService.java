package com.techstore.productservice.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.List;

/**
 * Verifies JWTs issued by user-service. This service never issues
 * tokens; it only checks the signature/expiry with the shared
 * JWT_SECRET and builds the principal from the claims
 * (subject = email, userId, roles e.g. ROLE_ADMIN).
 */
@Service
public class JwtService {

    private final SecretKey signingKey;

    public JwtService(@Value("${app.jwt.secret}") String secret) {
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
    }

    /**
     * Parses and verifies a token. Throws a JwtException (or
     * IllegalArgumentException) if the signature is wrong or the
     * token is expired/malformed; callers treat that as
     * "not authenticated".
     */
    public UserPrincipal parsePrincipal(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        Long userId = claims.get("userId", Number.class) != null
                ? claims.get("userId", Number.class).longValue()
                : null;
        String email = claims.getSubject();

        List<GrantedAuthority> authorities = extractRoles(claims).stream()
                .map(role -> (GrantedAuthority) new SimpleGrantedAuthority(normalizeRole(role)))
                .toList();

        return new UserPrincipal(userId, email, authorities);
    }

    private List<String> extractRoles(Claims claims) {
        Object roles = claims.get("roles");
        if (roles instanceof Collection<?> collection) {
            return collection.stream().map(String::valueOf).toList();
        }
        if (roles instanceof String single && !single.isBlank()) {
            return List.of(single.split(","));
        }
        return List.of();
    }

    private String normalizeRole(String role) {
        String trimmed = role.trim();
        return trimmed.startsWith("ROLE_") ? trimmed : "ROLE_" + trimmed;
    }
}
