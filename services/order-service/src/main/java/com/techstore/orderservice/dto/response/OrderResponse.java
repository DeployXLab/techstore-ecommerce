package com.techstore.orderservice.dto.response;

import com.techstore.orderservice.entity.DeliveryType;
import com.techstore.orderservice.entity.OrderStatus;
import com.techstore.orderservice.entity.PaymentMethod;
import com.techstore.orderservice.entity.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Same shape as the monolith. customerName/customerEmail are the
 * snapshots stored on the order at checkout (from the JWT), not a
 * live lookup in user-service.
 */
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
