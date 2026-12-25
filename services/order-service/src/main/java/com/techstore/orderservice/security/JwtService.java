package com.techstore.orderservice.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.List;

/**
 * Verifies JWTs issued by user-service with the shared JWT_SECRET.
 * Token format is unchanged from the monolith/user-service: subject
 * is the email, with {@code userId} and {@code roles} claims. A
 * {@code name} or {@code fullName} claim is used when present (the
 * current user-service does not send one; checkout then falls back
 * to the shipping name for the customer-name snapshot).
 */
@Service
public class JwtService {

    private final SecretKey signingKey;
    private final long expirationMs;

    public JwtService(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiration-ms:86400000}") long expirationMs
    ) {
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
        this.expirationMs = expirationMs;
    }

    /**
     * Parses and verifies a token, returning the caller described by
     * its claims. Throws if the signature/expiry check fails or the
     * required userId/subject claims are missing.
     */
    public AuthenticatedUser parseToken(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        String email = claims.getSubject();
        Long userId = toLong(claims.get("userId"));
        if (email == null || email.isBlank() || userId == null) {
            throw new IllegalArgumentException("Token is missing subject or userId claim.");
        }

        String name = firstNonBlank(
                claims.get("name", String.class),
                claims.get("fullName", String.class),
                claims.get("full_name", String.class)
        );

        return new AuthenticatedUser(userId, email, name, parseRoles(claims.get("roles")));
    }

    /**
     * Mints a token in the same format user-service issues. Not used
     * by any endpoint here — it exists so tests (and local manual
     * checks) can create tokens without a running user-service.
     */
    public String generateToken(Long userId, String email, String name, List<String> roles) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + expirationMs);
        var builder = Jwts.builder()
                .subject(email)
                .claim("userId", userId)
                .claim("roles", roles)
                .issuedAt(now)
                .expiration(expiry);
        if (name != null && !name.isBlank()) {
            builder.claim("name", name);
        }
        return builder.signWith(signingKey).compact();
    }

    private List<String> parseRoles(Object rolesClaim) {
        List<String> roles = new ArrayList<>();
        if (rolesClaim instanceof Collection<?> collection) {
            for (Object role : collection) {
                if (role != null && !role.toString().isBlank()) {
                    roles.add(normalizeRole(role.toString().trim()));
                }
            }
        } else if (rolesClaim instanceof String single && !single.isBlank()) {
            for (String role : single.split(",")) {
                if (!role.isBlank()) {
                    roles.add(normalizeRole(role.trim()));
                }
            }
        }
        if (roles.isEmpty()) {
            roles.add("ROLE_CUSTOMER");
        }
        return List.copyOf(roles);
    }

    private String normalizeRole(String role) {
        return role.startsWith("ROLE_") ? role : "ROLE_" + role;
    }

    private Long toLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value instanceof String text && !text.isBlank()) {
            try {
                return Long.parseLong(text.trim());
            } catch (NumberFormatException ex) {
                return null;
            }
        }
        return null;
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return null;
    }
}
