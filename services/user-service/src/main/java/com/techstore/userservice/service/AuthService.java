package com.techstore.userservice.service;

import com.techstore.userservice.dto.request.LoginRequest;
import com.techstore.userservice.dto.request.RegisterRequest;
import com.techstore.userservice.dto.request.UpdateProfileRequest;
import com.techstore.userservice.dto.response.AuthResponse;
import com.techstore.userservice.dto.response.UserResponse;

public interface AuthService {
    AuthResponse register(RegisterRequest request);
    AuthResponse login(LoginRequest request);
    UserResponse getCurrentUser(Long userId);
    UserResponse updateProfile(Long userId, UpdateProfileRequest request);
}
