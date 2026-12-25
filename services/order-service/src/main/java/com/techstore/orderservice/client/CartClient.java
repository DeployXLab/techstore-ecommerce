package com.techstore.orderservice.client;

import java.util.List;

/**
 * Internal cart-service API. Behind an interface so checkout logic
 * can be unit-tested with mocks. All calls carry the
 * X-Internal-Service-Key header.
 */
public interface CartClient {

    /**
     * GET /internal/v1/carts/{userId}/items — the customer's current
     * cart lines. An empty list means an empty (or missing) cart.
     */
    List<InternalItem> getItems(Long userId);

    /** DELETE /internal/v1/carts/{userId}/items — empties the cart. */
    void clearItems(Long userId);
}
