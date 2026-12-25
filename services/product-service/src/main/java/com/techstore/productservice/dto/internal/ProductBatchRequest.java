package com.techstore.productservice.dto.internal;

import jakarta.validation.constraints.NotNull;

import java.util.List;

/** Internal API: POST /internal/v1/products/batch */
public record ProductBatchRequest(
    @NotNull(message = "productIds is required")
    List<@NotNull Long> productIds
) {}
