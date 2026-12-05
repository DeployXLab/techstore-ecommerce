package com.techstore.api.dto.response;

import java.math.BigDecimal;
import java.util.List;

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
