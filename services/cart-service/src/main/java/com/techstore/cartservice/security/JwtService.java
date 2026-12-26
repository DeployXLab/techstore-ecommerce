package com.techstore.cartservice.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Service;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;

/**
 * Verifies tokens issued by user-service with the shared JWT_SECRET.
 * This service never issues tokens and never reads the user database.
 */
@Service
public class JwtService {

    private final JwtDecoder decoder;

    public JwtService(@Value("${app.jwt.secret}") String secret) {
        byte[] key = secret.getBytes(StandardCharsets.UTF_8);
        if (key.length < 32) {
            throw new IllegalArgumentException("JWT secret must be at least 32 bytes.");
        }
        // Match the algorithm selected by user-service for the shared key length.
        MacAlgorithm algorithm = key.length >= 64 ? MacAlgorithm.HS512
                : key.length >= 48 ? MacAlgorithm.HS384 : MacAlgorithm.HS256;
        NimbusJwtDecoder verifier = NimbusJwtDecoder.withSecretKey(
                new SecretKeySpec(key, algorithm.getName().replace("HS", "HmacSHA")))
                .macAlgorithm(algorithm).build();
        verifier.setJwtValidator(new JwtTimestampValidator(Duration.ZERO));
        this.decoder = verifier;
    }

    public UserPrincipal extractPrincipal(String token) {
        Jwt claims = decoder.decode(token);
        Object userIdClaim = claims.getClaim("userId");
        if (!(userIdClaim instanceof Number) || claims.getSubject() == null) {
            throw new IllegalArgumentException("Token is missing userId/email claims.");
        }
        List<String> roles = claims.getClaim("roles");
        var authorities = (roles == null ? List.<String>of() : roles).stream()
                .map(SimpleGrantedAuthority::new)
                .toList();
        return new UserPrincipal(((Number) userIdClaim).longValue(), claims.getSubject(), authorities);
    }
}
