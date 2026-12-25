package com.techstore.userservice.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AddressRequest(
    @NotBlank(message = "Label is required")
    @Size(max = 50)
    String label,

    @NotBlank(message = "Recipient name is required")
    @Size(max = 120)
    String recipientName,

    @NotBlank(message = "Phone is required")
    @Size(max = 30)
    String phone,

    @NotBlank(message = "Street address is required")
    @Size(max = 255)
    String streetAddress,

    @NotBlank(message = "City is required")
    @Size(max = 100)
    String city,

    @NotBlank(message = "Postal code is required")
    @Size(max = 20)
    String postalCode,

    boolean defaultAddress
) {}
