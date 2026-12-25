package com.techstore.orderservice.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.techstore.orderservice.dto.response.ProductResponse;

import java.math.BigDecimal;
import java.util.List;

/**
 * Internal product-service API. Behind an interface so checkout,
 * cancellation and dashboard logic can be unit-tested with mocks.
 * All calls carry the X-Internal-Service-Key header.
 */
public interface ProductClient {

    /**
     * POST /internal/v1/products/reserve — atomically checks and
     * deducts stock, returning price/name snapshots for the order.
     * Throws DownstreamServiceException on failure (e.g. 409 when
     * stock is insufficient); no stock is held in that case.
     */
    List<ReservedItem> reserve(List<InternalItem> items);

    /**
     * POST /internal/v1/products/restore — puts stock back. Used when
     * order creation fails after a reserve, and on cancellation.
     */
    void restore(List<InternalItem> items);

    /** GET /internal/v1/products/stats — figures for the admin dashboard. */
    ProductStats getStats();

    /** Snapshot returned by reserve for one ordered product. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record ReservedItem(
            Long productId,
            String slug,
            String name,
            String sku,
            String imageUrl,
            BigDecimal unitPrice,
            Integer quantity,
            BigDecimal lineTotal
    ) {}

    /** Dashboard product figures from product-service. */
    record ProductStats(
            long totalProducts,
            long lowStockCount,
            long outOfStockCount,
            List<ProductResponse> lowStockProducts
    ) {}
}
