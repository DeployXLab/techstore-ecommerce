package com.techstore.api.dto.request;

import com.techstore.api.entity.DeliveryType;
import com.techstore.api.entity.PaymentMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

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
