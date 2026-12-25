package com.techstore.orderservice.dto.request;

import com.techstore.orderservice.entity.DeliveryType;
import com.techstore.orderservice.entity.PaymentMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Same shape and validation as the monolith. When {@code items} is
 * absent or empty, checkout uses the customer's cart from
 * cart-service instead.
 */
public record CheckoutRequest(
    @NotBlank(message = "Recipient name is required")
    @Size(max = 120)
    String shippingName,

    @NotBlank(message = "Phone number is required")
    @Size(max = 30)
    String shippingPhone,

    @NotBlank(message = "Shipping address is required")
    @Size(max = 255)
    String shippingAddress,

    @NotBlank(message = "City is required")
    @Size(max = 100)
    String shippingCity,

    @NotBlank(message = "Postal code is required")
    @Size(max = 20)
    String shippingPostalCode,

    @NotNull(message = "Delivery type is required")
    DeliveryType deliveryType,

    @NotNull(message = "Payment method is required")
    PaymentMethod paymentMethod,

    @Size(max = 500)
    String notes,

    @Valid
    List<CartItemRequest> items
) {}
