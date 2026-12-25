package com.techstore.productservice.dto.request;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record ProductRequest(
    @NotBlank(message = "SKU is required")
    @Size(max = 60)
    String sku,

    @NotBlank(message = "Product name is required")
    @Size(max = 200)
    String name,

    @NotBlank(message = "Brand is required")
    @Size(max = 100)
    String brand,

    @NotBlank(message = "Category slug is required")
    String categorySlug,

    @NotBlank(message = "Short description is required")
    @Size(max = 400)
    String shortDescription,

    @NotBlank(message = "Description is required")
    String description,

    @NotNull(message = "Price is required")
    @DecimalMin(value = "0.01", message = "Price must be greater than zero")
    BigDecimal price,

    @DecimalMin(value = "0.0", message = "Discount price cannot be negative")
    BigDecimal discountPrice,

    @NotNull(message = "Stock quantity is required")
    @Min(value = 0, message = "Stock quantity cannot be negative")
    Integer stockQuantity,

    @Min(value = 0)
    Integer lowStockThreshold,

    @Min(value = 0)
    Integer warrantyMonths,

    @NotBlank(message = "Primary image URL is required")
    @Size(max = 500)
    String imageUrl,

    List<String> galleryImages,
    Map<String, String> specifications,
    Boolean trending,
    Boolean newArrival,
    Boolean specialOffer,
    Boolean active
) {}
