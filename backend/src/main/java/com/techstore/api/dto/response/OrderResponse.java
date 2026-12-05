package com.techstore.api.dto.response;

import com.techstore.api.entity.DeliveryType;
import com.techstore.api.entity.OrderStatus;
import com.techstore.api.entity.PaymentMethod;
import com.techstore.api.entity.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(
    Long id,
    String orderNumber,
    Long userId,
    String customerName,
    String customerEmail,
    OrderStatus status,
    PaymentMethod paymentMethod,
    PaymentStatus paymentStatus,
    DeliveryType deliveryType,
    BigDecimal subtotal,
    BigDecimal shippingFee,
    BigDecimal totalAmount,
    String shippingName,
    String shippingPhone,
    String shippingAddress,
    String shippingCity,
    String shippingPostalCode,
    String notes,
    List<OrderItemResponse> items,
    Instant createdAt,
    Instant updatedAt
) {}
