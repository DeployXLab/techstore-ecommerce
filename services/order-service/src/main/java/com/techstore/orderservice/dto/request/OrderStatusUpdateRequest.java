package com.techstore.orderservice.dto.request;

import com.techstore.orderservice.entity.OrderStatus;
import jakarta.validation.constraints.NotNull;

public record OrderStatusUpdateRequest(
    @NotNull(message = "Order status is required")
    OrderStatus status
) {}
