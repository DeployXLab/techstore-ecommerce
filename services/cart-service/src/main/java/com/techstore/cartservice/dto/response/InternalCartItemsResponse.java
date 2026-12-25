package com.techstore.cartservice.dto.response;

import java.util.List;

/** Internal contract for order-service: raw stored items for a user. */
public record InternalCartItemsResponse(Long userId, List<Item> items) {
    public record Item(Long productId, int quantity) {}
}
