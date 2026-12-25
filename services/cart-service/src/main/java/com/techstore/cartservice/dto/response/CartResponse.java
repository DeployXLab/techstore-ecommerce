package com.techstore.cartservice.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record CartResponse(
    Long id,
    List<CartItemResponse> items,
    int totalItems,
    BigDecimal subtotal,
    Instant updatedAt
) {}
