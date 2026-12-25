package com.techstore.userservice.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final String TEST_SECRET =
            "5465636853746F7265546573744A77745365637265744B6579466F72556E6974546573747332303236";

    @Test
    void generateAndValidateToken_succeedsForValidUser() {
        JwtService jwtService = new JwtService(TEST_SECRET, 3600000L);
        UserPrincipal principal = new UserPrincipal(
                1L,
                "Kasun Perera",
                "kasun@techstore.lk",
                "encoded",
                true,
                List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER"))
        );

        String token = jwtService.generateToken(principal);

        assertNotNull(token);
        assertEquals("kasun@techstore.lk", jwtService.extractUsername(token));
        assertTrue(jwtService.isTokenValid(token, principal));
    }

    @Test
    void isTokenValid_returnsFalseForDifferentUser() {
        JwtService jwtService = new JwtService(TEST_SECRET, 3600000L);
        UserPrincipal owner = new UserPrincipal(
                1L, "Kasun", "kasun@techstore.lk", "encoded", true,
                List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER"))
        );
        UserPrincipal other = new UserPrincipal(
                2L, "Other", "other@techstore.lk", "encoded", true,
                List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER"))
        );

        String token = jwtService.generateToken(owner);

        assertFalse(jwtService.isTokenValid(token, other));
        assertFalse(jwtService.isTokenValid("tampered.jwt.token", owner));
    }
}
