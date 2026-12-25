package com.techstore.orderservice.controller;

import com.techstore.orderservice.dto.request.CheckoutRequest;
import com.techstore.orderservice.dto.response.OrderResponse;
import com.techstore.orderservice.security.AuthenticatedUser;
import com.techstore.orderservice.security.SecurityUtils;
import com.techstore.orderservice.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    public ResponseEntity<OrderResponse> placeOrder(@Valid @RequestBody CheckoutRequest request) {
        AuthenticatedUser user = SecurityUtils.getCurrentUser();
        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.placeOrder(user, request));
    }

    @GetMapping
    public ResponseEntity<List<OrderResponse>> getMyOrders() {
        return ResponseEntity.ok(orderService.getCustomerOrders(SecurityUtils.getCurrentUser().id()));
    }

    @GetMapping("/id/{id}")
    public ResponseEntity<OrderResponse> getOrderById(@PathVariable Long id) {
        return ResponseEntity.ok(
                orderService.getOrderById(id, SecurityUtils.getCurrentUser().id(), SecurityUtils.isAdmin())
        );
    }

    @GetMapping("/{orderNumber}")
    public ResponseEntity<OrderResponse> getOrderByNumber(@PathVariable String orderNumber) {
        return ResponseEntity.ok(
                orderService.getOrderByNumber(orderNumber, SecurityUtils.getCurrentUser().id(), SecurityUtils.isAdmin())
        );
    }

    @PatchMapping("/{orderNumber}/cancel")
    public ResponseEntity<OrderResponse> cancelOrder(@PathVariable String orderNumber) {
        return ResponseEntity.ok(
                orderService.cancelOrder(orderNumber, SecurityUtils.getCurrentUser().id(), SecurityUtils.isAdmin())
        );
    }
}
