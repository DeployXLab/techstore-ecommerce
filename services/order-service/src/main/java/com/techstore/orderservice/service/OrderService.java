package com.techstore.orderservice.service;

import com.techstore.orderservice.dto.request.CheckoutRequest;
import com.techstore.orderservice.dto.request.OrderStatusUpdateRequest;
import com.techstore.orderservice.dto.response.AdminDashboardResponse;
import com.techstore.orderservice.dto.response.OrderResponse;
import com.techstore.orderservice.security.AuthenticatedUser;

import java.util.List;

public interface OrderService {
    OrderResponse placeOrder(AuthenticatedUser user, CheckoutRequest request);
    List<OrderResponse> getCustomerOrders(Long userId);
    OrderResponse getOrderById(Long orderId, Long requesterId, boolean isAdmin);
    OrderResponse getOrderByNumber(String orderNumber, Long requesterId, boolean isAdmin);
    OrderResponse cancelOrder(String orderNumber, Long requesterId, boolean isAdmin);
    List<OrderResponse> getAllOrders();
    OrderResponse updateOrderStatus(String orderNumber, OrderStatusUpdateRequest request);
    AdminDashboardResponse getAdminDashboard();
}
