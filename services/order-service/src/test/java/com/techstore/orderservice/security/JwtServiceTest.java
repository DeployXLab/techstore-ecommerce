package com.techstore.orderservice.security;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private final JwtService jwtService =
            new JwtService("test-only-jwt-secret-change-me-32-characters", 86400000);

    @Test
    void parseToken_readsClaimsIssuedByUserService() {
        String token = jwtService.generateToken(
                999L, "new@techstore.lk", null, List.of("ROLE_CUSTOMER"));

        AuthenticatedUser user = jwtService.parseToken(token);

        assertEquals(999L, user.id());
        assertEquals("new@techstore.lk", user.email());
        assertNull(user.name());
        assertEquals(List.of("ROLE_CUSTOMER"), user.roles());
        assertFalse(user.isAdmin());
    }

    @Test
    void parseToken_adminRoleAndNameClaim() {
        String token = jwtService.generateToken(
                1L, "admin@techstore.lk", "Admin User", List.of("ROLE_ADMIN", "ROLE_CUSTOMER"));

        AuthenticatedUser user = jwtService.parseToken(token);

        assertTrue(user.isAdmin());
        assertEquals("Admin User", user.name());
    }

    @Test
    void parseToken_rejectsTokenSignedWithAnotherSecret() {
        JwtService other = new JwtService("another-secret-that-is-also-32-characters", 86400000);
        String token = other.generateToken(1L, "a@b.lk", null, List.of("ROLE_ADMIN"));

        assertThrows(Exception.class, () -> jwtService.parseToken(token));
    }
}
