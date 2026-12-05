package com.techstore.api.service;

import com.techstore.api.dto.request.CartItemRequest;
import com.techstore.api.dto.request.UpdateCartItemRequest;
import com.techstore.api.dto.response.CartResponse;

public interface CartService {
    CartResponse getCart(Long userId);
    CartResponse addItem(Long userId, CartItemRequest request);
    CartResponse updateItemQuantity(Long userId, Long productId, UpdateCartItemRequest request);
    CartResponse removeItem(Long userId, Long productId);
    void clearCart(Long userId);
}
