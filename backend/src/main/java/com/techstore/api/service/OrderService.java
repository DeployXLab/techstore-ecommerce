package com.techstore.api.service;

import com.techstore.api.dto.request.CheckoutRequest;
import com.techstore.api.dto.request.OrderStatusUpdateRequest;
import com.techstore.api.dto.response.AdminDashboardResponse;
import com.techstore.api.dto.response.OrderResponse;

import java.util.List;

public interface OrderService {
    OrderResponse placeOrder(Long userId, CheckoutRequest request);
    List<OrderResponse> getCustomerOrders(Long userId);
    OrderResponse getOrderById(Long orderId, Long requesterId, boolean isAdmin);
    OrderResponse getOrderByNumber(String orderNumber, Long requesterId, boolean isAdmin);
    OrderResponse cancelOrder(String orderNumber, Long requesterId, boolean isAdmin);
    List<OrderResponse> getAllOrders();
    OrderResponse updateOrderStatus(String orderNumber, OrderStatusUpdateRequest request);
    AdminDashboardResponse getAdminDashboard();
}
