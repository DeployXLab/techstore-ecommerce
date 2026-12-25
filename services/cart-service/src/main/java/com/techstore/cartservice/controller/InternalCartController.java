package com.techstore.cartservice.controller;

import com.techstore.cartservice.dto.response.InternalCartItemsResponse;
import com.techstore.cartservice.service.CartService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Service-to-service only (order-service). Guarded by
 * InternalServiceKeyFilter (X-Internal-Service-Key); no JWT needed.
 * GET returns the raw stored items — order-service must re-validate
 * product existence/active/stock/price with product-service at checkout.
 * DELETE clears the cart after a successful order; 204 even if no cart.
 */
@RestController
@RequestMapping("/internal/v1/carts")
@RequiredArgsConstructor
public class InternalCartController {

    private final CartService cartService;

    @GetMapping("/{userId}/items")
    public ResponseEntity<InternalCartItemsResponse> getItems(@PathVariable Long userId) {
        return ResponseEntity.ok(cartService.getInternalItems(userId));
    }

    @DeleteMapping("/{userId}/items")
    public ResponseEntity<Void> clearItems(@PathVariable Long userId) {
        cartService.clearCart(userId);
        return ResponseEntity.noContent().build();
    }
}
