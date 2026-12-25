package com.techstore.orderservice.dto.response;

import java.math.BigDecimal;
import java.util.List;

/**
 * Same shape as the monolith. Revenue/order figures come from this
 * service's orders; the product figures and low-stock list come from
 * product-service's internal stats endpoint.
 */
public record AdminDashboardResponse(
    BigDecimal totalRevenue,
    long totalOrders,
    long pendingOrders,
    long totalProducts,
    long lowStockCount,
    long outOfStockCount,
    List<OrderResponse> recentOrders,
    List<ProductResponse> lowStockProducts
) {}
