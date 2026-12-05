package com.techstore.api.dto.response;

import java.math.BigDecimal;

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
