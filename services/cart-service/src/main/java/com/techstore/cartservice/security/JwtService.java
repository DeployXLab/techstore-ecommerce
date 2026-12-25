package com.techstore.cartservice.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Verifies tokens issued by user-service with the shared JWT_SECRET.
 * This service never issues tokens and never reads the user database.
 */
@Service
public class JwtService {

    private final SecretKey signingKey;

    public JwtService(@Value("${app.jwt.secret}") String secret) {
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /** Throws (JwtException) on bad signature/expiry/missing claims. */
    public UserPrincipal extractPrincipal(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        Object userIdClaim = claims.get("userId");
        if (!(userIdClaim instanceof Number) || claims.getSubject() == null) {
            throw new IllegalArgumentException("Token is missing userId/email claims.");
        }
        List<String> roles = claims.get("roles", List.class);
        var authorities = (roles == null ? List.<String>of() : roles).stream()
                .map(SimpleGrantedAuthority::new)
                .toList();
        return new UserPrincipal(((Number) userIdClaim).longValue(), claims.getSubject(), authorities);
    }
}
