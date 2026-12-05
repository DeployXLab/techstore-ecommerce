package com.techstore.api.service.impl;

import com.techstore.api.dto.request.RegisterRequest;
import com.techstore.api.dto.response.AuthResponse;
import com.techstore.api.entity.Role;
import com.techstore.api.entity.RoleName;
import com.techstore.api.entity.User;
import com.techstore.api.exception.ConflictException;
import com.techstore.api.repository.RoleRepository;
import com.techstore.api.repository.UserRepository;
import com.techstore.api.security.JwtService;
import com.techstore.api.service.DtoMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock private UserRepository userRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private AuthenticationManager authenticationManager;

    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private AuthServiceImpl authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        jwtService = new JwtService(
                "5465636853746F7265546573744A77745365637265744B6579466F72556E6974546573747332303236",
                3600000L
        );
        authService = new AuthServiceImpl(
                userRepository, roleRepository, passwordEncoder, authenticationManager, jwtService, new DtoMapper()
        );
    }

    @Test
    void register_hashesPasswordAndIssuesJwt() {
        RegisterRequest req = new RegisterRequest("Nimali Silva", "nimali@techstore.lk", "+94771112233", "secret123");
        Role customerRole = Role.builder().id(1L).name(RoleName.ROLE_CUSTOMER).build();

        when(userRepository.existsByEmailIgnoreCase("nimali@techstore.lk")).thenReturn(false);
        when(roleRepository.findByName(RoleName.ROLE_CUSTOMER)).thenReturn(Optional.of(customerRole));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(10L);
            return u;
        });

        AuthResponse res = authService.register(req);

        assertNotNull(res.token());
        assertEquals("nimali@techstore.lk", res.user().email());
        assertEquals("CUSTOMER", res.user().role());
        verify(userRepository).save(argThat(u -> passwordEncoder.matches("secret123", u.getPasswordHash())));
    }

    @Test
    void register_throwsConflictWhenEmailAlreadyExists() {
        RegisterRequest req = new RegisterRequest("Nimali", "dup@techstore.lk", "+94771112233", "secret123");
        when(userRepository.existsByEmailIgnoreCase("dup@techstore.lk")).thenReturn(true);

        assertThrows(ConflictException.class, () -> authService.register(req));
        verify(userRepository, never()).save(any());
    }
}
