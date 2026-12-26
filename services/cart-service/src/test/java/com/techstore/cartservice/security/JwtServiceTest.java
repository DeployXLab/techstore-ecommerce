package com.techstore.cartservice.security;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.JwtException;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final String SECRET = "test-only-jwt-secret-change-me-0123456789abcdef";

    private String token(String secret, JWSAlgorithm algorithm, long lifetimeMillis) throws Exception {
        var claims = new JWTClaimsSet.Builder()
                .subject("kasun@techstore.lk")
                .claim("userId", 7L)
                .claim("roles", List.of("ROLE_CUSTOMER"))
                .issueTime(new Date(System.currentTimeMillis() - 60000))
                .expirationTime(new Date(System.currentTimeMillis() + lifetimeMillis))
                .build();
        SignedJWT jwt = new SignedJWT(new JWSHeader(algorithm), claims);
        jwt.sign(new MACSigner(secret.getBytes(StandardCharsets.UTF_8)));
        return jwt.serialize();
    }

    @Test
    void extractPrincipal_readsUserIdEmailAndRoles() throws Exception {
        UserPrincipal p = new JwtService(SECRET).extractPrincipal(token(SECRET, JWSAlgorithm.HS256, 60000));
        assertEquals(7L, p.getId());
        assertEquals("kasun@techstore.lk", p.getEmail());
        assertTrue(p.getAuthorities().stream()
                .anyMatch(a -> "ROLE_CUSTOMER".equals(a.getAuthority())));
    }

    @Test
    void extractPrincipal_rejectsWrongSecret() throws Exception {
        JwtService jwtService = new JwtService(SECRET);
        String foreign = token("another-secret-that-is-long-enough-0123456789", JWSAlgorithm.HS256, 60000);
        assertThrows(JwtException.class, () -> jwtService.extractPrincipal(foreign));
    }

    @Test
    void rejectsExpiredTokenWithoutGracePeriod() throws Exception {
        String expired = token(SECRET, JWSAlgorithm.HS256, -5000);
        assertThrows(JwtException.class, () -> new JwtService(SECRET).extractPrincipal(expired));
    }

    @Test
    void matchesIssuerAlgorithmForLongerKeys() throws Exception {
        String medium = "a".repeat(48);
        String large = "b".repeat(64);
        assertEquals(7L, new JwtService(medium).extractPrincipal(token(medium, JWSAlgorithm.HS384, 60000)).getId());
        assertEquals(7L, new JwtService(large).extractPrincipal(token(large, JWSAlgorithm.HS512, 60000)).getId());
        String mismatched = token(large, JWSAlgorithm.HS256, 60000);
        assertThrows(JwtException.class, () -> new JwtService(large).extractPrincipal(mismatched));
    }
}
