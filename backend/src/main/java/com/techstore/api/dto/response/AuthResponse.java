package com.techstore.api.dto.response;

public record AuthResponse(
    String token,
    UserResponse user
) {}
