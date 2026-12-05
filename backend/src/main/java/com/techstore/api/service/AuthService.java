package com.techstore.api.service;

import com.techstore.api.dto.request.LoginRequest;
import com.techstore.api.dto.request.RegisterRequest;
import com.techstore.api.dto.request.UpdateProfileRequest;
import com.techstore.api.dto.response.AuthResponse;
import com.techstore.api.dto.response.UserResponse;

public interface AuthService {
    AuthResponse register(RegisterRequest request);
    AuthResponse login(LoginRequest request);
    UserResponse getCurrentUser(Long userId);
    UserResponse updateProfile(Long userId, UpdateProfileRequest request);
}
