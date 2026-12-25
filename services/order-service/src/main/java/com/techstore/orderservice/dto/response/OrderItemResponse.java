package com.techstore.orderservice.dto.response;

import java.math.BigDecimal;

/** Same shape as the monolith. */
public record OrderItemResponse(
    Long productId,
    String productSlug,
    String productName,
    String productSku,
    String imageUrl,
    BigDecimal unitPrice,
    int quantity,
    BigDecimal lineTotal
) {}
