package com.techstore.cartservice.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final String SECRET = "test-only-jwt-secret-change-me-0123456789abcdef";

    private String token(String secret) {
        SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        return Jwts.builder()
                .subject("kasun@techstore.lk")
                .claim("userId", 7L)
                .claim("roles", List.of("ROLE_CUSTOMER"))
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 3600_000))
                .signWith(key)
                .compact();
    }

    @Test
    void extractPrincipal_readsUserIdEmailAndRoles() {
        UserPrincipal p = new JwtService(SECRET).extractPrincipal(token(SECRET));
        assertEquals(7L, p.getId());
        assertEquals("kasun@techstore.lk", p.getEmail());
        assertTrue(p.getAuthorities().stream()
                .anyMatch(a -> "ROLE_CUSTOMER".equals(a.getAuthority())));
    }

    @Test
    void extractPrincipal_rejectsWrongSecret() {
        JwtService jwtService = new JwtService(SECRET);
        String foreign = token("another-secret-that-is-long-enough-0123456789");
        assertThrows(Exception.class, () -> jwtService.extractPrincipal(foreign));
    }
}
