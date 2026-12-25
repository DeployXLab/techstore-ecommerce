package com.techstore.userservice.service.impl;

import com.techstore.userservice.dto.request.LoginRequest;
import com.techstore.userservice.dto.request.RegisterRequest;
import com.techstore.userservice.dto.request.UpdateProfileRequest;
import com.techstore.userservice.dto.response.AuthResponse;
import com.techstore.userservice.dto.response.UserResponse;
import com.techstore.userservice.entity.Role;
import com.techstore.userservice.entity.RoleName;
import com.techstore.userservice.entity.User;
import com.techstore.userservice.exception.ConflictException;
import com.techstore.userservice.exception.ResourceNotFoundException;
import com.techstore.userservice.repository.RoleRepository;
import com.techstore.userservice.repository.UserRepository;
import com.techstore.userservice.security.JwtService;
import com.techstore.userservice.security.UserPrincipal;
import com.techstore.userservice.service.AuthService;
import com.techstore.userservice.service.DtoMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final DtoMapper dtoMapper;

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("An account with email '" + normalizedEmail + "' already exists.");
        }

        Role customerRole = roleRepository.findByName(RoleName.ROLE_CUSTOMER)
                .orElseThrow(() -> new ResourceNotFoundException("Default customer role not configured."));

        User user = User.builder()
                .fullName(request.fullName().trim())
                .email(normalizedEmail)
                .phone(request.phone().trim())
                .passwordHash(passwordEncoder.encode(request.password()))
                .roles(Set.of(customerRole))
                .enabled(true)
                .build();

        User saved = userRepository.save(user);
        UserPrincipal principal = new UserPrincipal(saved);
        String token = jwtService.generateToken(principal);
        return new AuthResponse(token, dtoMapper.toUserResponse(saved));
    }

    @Override
    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email().trim().toLowerCase(), request.password())
        );

        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        String token = jwtService.generateToken(principal);
        return new AuthResponse(token, dtoMapper.toUserResponse(user));
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        return dtoMapper.toUserResponse(user);
    }

    @Override
    @Transactional
    public UserResponse updateProfile(Long userId, UpdateProfileRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        user.setFullName(request.fullName().trim());
        user.setPhone(request.phone().trim());
        return dtoMapper.toUserResponse(userRepository.save(user));
    }
}
