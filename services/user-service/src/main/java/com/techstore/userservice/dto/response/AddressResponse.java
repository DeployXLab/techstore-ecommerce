package com.techstore.userservice.dto.response;

import java.time.Instant;

public record AddressResponse(
    Long id,
    String label,
    String recipientName,
    String phone,
    String streetAddress,
    String city,
    String postalCode,
    boolean defaultAddress,
    Instant createdAt
) {}
