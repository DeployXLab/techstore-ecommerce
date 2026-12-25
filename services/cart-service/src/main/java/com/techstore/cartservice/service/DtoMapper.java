package com.techstore.cartservice.service;

import com.techstore.cartservice.dto.response.CartItemResponse;
import com.techstore.cartservice.dto.response.CartResponse;
import com.techstore.cartservice.dto.response.ProductResponse;
import com.techstore.cartservice.entity.Cart;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Component
public class DtoMapper {

    /**
     * Builds the public cart view from stored items + live product data.
     * Items whose product is now missing or inactive are EXCLUDED from the
     * response and totals (the stored row is kept, not deleted: if the
     * product is re-activated it reappears, and the user can still remove
     * it explicitly). Checkout must re-validate via the internal items
     * endpoint + product-service, so nothing unavailable can be ordered
     * just because a stale row exists.
     */
    public CartResponse toCartResponse(Cart cart, Map<Long, ProductResponse> productsById) {
        List<CartItemResponse> itemResponses = cart.getItems().stream()
                .sorted(Comparator.comparing(i -> i.getId() == null ? Long.MAX_VALUE : i.getId()))
                .filter(item -> {
                    ProductResponse p = productsById.get(item.getProductId());
                    return p != null && p.active();
                })
                .map(item -> {
                    ProductResponse product = productsById.get(item.getProductId());
                    BigDecimal lineTotal = product.effectivePrice()
                            .multiply(BigDecimal.valueOf(item.getQuantity()));
                    return new CartItemResponse(item.getId(), product, item.getQuantity(), lineTotal);
                })
                .toList();

        int totalItems = itemResponses.stream().mapToInt(CartItemResponse::quantity).sum();
        BigDecimal subtotal = itemResponses.stream()
                .map(CartItemResponse::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new CartResponse(cart.getId(), itemResponses, totalItems, subtotal, cart.getUpdatedAt());
    }
}
