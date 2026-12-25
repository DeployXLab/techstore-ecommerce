package com.techstore.cartservice.service;

import com.techstore.cartservice.dto.request.CartItemRequest;
import com.techstore.cartservice.dto.request.UpdateCartItemRequest;
import com.techstore.cartservice.dto.response.CartResponse;
import com.techstore.cartservice.dto.response.InternalCartItemsResponse;

public interface CartService {
    CartResponse getCart(Long userId);
    CartResponse addItem(Long userId, CartItemRequest request);
    CartResponse updateItemQuantity(Long userId, Long productId, UpdateCartItemRequest request);
    CartResponse removeItem(Long userId, Long productId);
    void clearCart(Long userId);

    /** Internal (order-service): raw stored items, no product lookup. */
    InternalCartItemsResponse getInternalItems(Long userId);
}
