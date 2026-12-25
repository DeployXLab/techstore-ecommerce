package com.techstore.productservice.dto.internal;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * Internal API body shared by reserve and restore:
 * {"items":[{"productId":1,"quantity":2}]}
 * Duplicate productIds are aggregated by the service.
 */
public record StockItemsRequest(
    @NotEmpty(message = "items is required")
    List<@Valid Item> items
) {
    public record Item(
        @NotNull(message = "productId is required")
        Long productId,

        @NotNull(message = "quantity is required")
        @Min(value = 1, message = "quantity must be at least 1")
        Integer quantity
    ) {}
}
