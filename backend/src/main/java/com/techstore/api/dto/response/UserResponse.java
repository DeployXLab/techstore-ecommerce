package com.techstore.api.dto.response;

import java.time.Instant;

public record UserResponse(
    Long id,
    String fullName,
    String email,
    String phone,
    String role,
    Instant createdAt
) {}
