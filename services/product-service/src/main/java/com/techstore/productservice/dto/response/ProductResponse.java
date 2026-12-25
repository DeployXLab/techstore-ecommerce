package com.techstore.productservice.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record ProductResponse(
    Long id,
    String sku,
    String name,
    String slug,
    String brand,
    Long categoryId,
    String categorySlug,
    String categoryName,
    String shortDescription,
    String description,
    BigDecimal price,
    BigDecimal discountPrice,
    int stockQuantity,
    int lowStockThreshold,
    int warrantyMonths,
    String imageUrl,
    List<String> galleryImages,
    Map<String, String> specifications,
    boolean trending,
    boolean newArrival,
    boolean specialOffer,
    boolean active,
    double rating,
    int reviewCount,
    Instant createdAt
) {}
