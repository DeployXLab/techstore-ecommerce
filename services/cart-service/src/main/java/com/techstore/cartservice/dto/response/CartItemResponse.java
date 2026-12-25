package com.techstore.cartservice.dto.response;

import java.math.BigDecimal;

public record CartItemResponse(
    Long id,
    ProductResponse product,
    int quantity,
    BigDecimal lineTotal
) {}
