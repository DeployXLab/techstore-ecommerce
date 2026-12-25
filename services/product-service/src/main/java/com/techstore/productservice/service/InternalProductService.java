package com.techstore.productservice.service;

import com.techstore.productservice.dto.internal.ProductBatchRequest;
import com.techstore.productservice.dto.internal.ProductStatsResponse;
import com.techstore.productservice.dto.internal.ReserveStockResponse;
import com.techstore.productservice.dto.internal.StockItemsRequest;
import com.techstore.productservice.dto.response.ProductResponse;

import java.util.List;

/**
 * Service-to-service operations for cart-service and order-service.
 * Exposed only under /internal/** behind the shared internal key.
 */
public interface InternalProductService {

    /**
     * Full product details for the requested ids, in the requested
     * order. Inactive products are included (their active flag says
     * so); ids that do not exist are omitted.
     */
    List<ProductResponse> getProductsBatch(ProductBatchRequest request);

    /**
     * Atomically decrements stock for all items (all-or-nothing).
     * Duplicate productIds are aggregated first. Missing or
     * inactive products fail with 404; insufficient stock fails
     * with the monolith's InsufficientStockException (422).
     */
    ReserveStockResponse reserveStock(StockItemsRequest request);

    /**
     * Increments stock back (e.g. order cancelled). Products that
     * no longer exist are ignored, matching the monolith's
     * restoreStock behaviour, so a cancellation never fails
     * because a product row was removed. Inactive products are
     * still restored.
     */
    void restoreStock(StockItemsRequest request);

    /** Dashboard product statistics (monolith definitions). */
    ProductStatsResponse getStats();
}
