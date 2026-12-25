package com.techstore.orderservice.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Same shape as the monolith/product-service ProductResponse. Used
 * for the low-stock list inside the admin dashboard, which is fetched
 * from product-service's internal stats endpoint. Unknown or missing
 * fields are tolerated so a product-service field addition cannot
 * break the dashboard.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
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
