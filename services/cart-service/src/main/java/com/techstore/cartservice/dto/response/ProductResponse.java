package com.techstore.cartservice.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/** Same shape as the monolith/product-service ProductResponse. */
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
) {
    /** Monolith rule: discount only when positive and below price. */
    public BigDecimal effectivePrice() {
        if (discountPrice != null && price != null
                && discountPrice.compareTo(BigDecimal.ZERO) > 0
                && discountPrice.compareTo(price) < 0) {
            return discountPrice;
        }
        return price;
    }
}
