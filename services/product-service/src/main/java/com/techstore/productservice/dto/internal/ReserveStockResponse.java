package com.techstore.productservice.dto.internal;

import java.math.BigDecimal;
import java.util.List;

/**
 * Internal API: result of POST /internal/v1/products/reserve.
 * Carries the snapshot fields order-service stores on an order
 * item (slug/name/sku/imageUrl/unitPrice), mirroring the
 * monolith's OrderItem snapshot.
 */
public record ReserveStockResponse(
    List<Item> items
) {
    public record Item(
        Long productId,
        String slug,
        String name,
        String sku,
        String imageUrl,
        BigDecimal unitPrice,
        int quantity,
        BigDecimal lineTotal
    ) {}
}
