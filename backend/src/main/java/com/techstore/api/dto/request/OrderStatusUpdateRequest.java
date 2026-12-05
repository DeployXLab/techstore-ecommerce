package com.techstore.api.dto.request;

import com.techstore.api.entity.OrderStatus;
import jakarta.validation.constraints.NotNull;

public record OrderStatusUpdateRequest(
    @NotNull(message = "Order status is required")
    OrderStatus status
) {}
