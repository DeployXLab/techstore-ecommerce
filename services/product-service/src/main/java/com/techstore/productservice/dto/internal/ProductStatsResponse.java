package com.techstore.productservice.dto.internal;

import com.techstore.productservice.dto.response.ProductResponse;

import java.util.List;

/**
 * Internal API: GET /internal/v1/products/stats.
 * Field definitions match the monolith admin dashboard
 * (OrderServiceImpl.getAdminDashboard): counts cover ALL
 * products including inactive ones; lowStockCount is
 * 0 < stock <= lowStockThreshold; outOfStockCount is stock == 0;
 * lowStockProducts is stock <= lowStockThreshold (so it includes
 * out-of-stock products), sorted by stock ascending.
 */
public record ProductStatsResponse(
    long totalProducts,
    long lowStockCount,
    long outOfStockCount,
    List<ProductResponse> lowStockProducts
) {}
