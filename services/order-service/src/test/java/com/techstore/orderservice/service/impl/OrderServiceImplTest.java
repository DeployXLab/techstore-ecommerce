package com.techstore.orderservice.service.impl;

import com.techstore.orderservice.client.CartClient;
import com.techstore.orderservice.client.InternalItem;
import com.techstore.orderservice.client.ProductClient;
import com.techstore.orderservice.dto.request.CartItemRequest;
import com.techstore.orderservice.dto.request.CheckoutRequest;
import com.techstore.orderservice.dto.request.OrderStatusUpdateRequest;
import com.techstore.orderservice.dto.response.AdminDashboardResponse;
import com.techstore.orderservice.dto.response.OrderResponse;
import com.techstore.orderservice.dto.response.ProductResponse;
import com.techstore.orderservice.entity.DeliveryType;
import com.techstore.orderservice.entity.Order;
import com.techstore.orderservice.entity.OrderItem;
import com.techstore.orderservice.entity.OrderStatus;
import com.techstore.orderservice.entity.PaymentMethod;
import com.techstore.orderservice.entity.PaymentStatus;
import com.techstore.orderservice.exception.BadRequestException;
import com.techstore.orderservice.exception.DownstreamServiceException;
import com.techstore.orderservice.repository.OrderRepository;
import com.techstore.orderservice.security.AuthenticatedUser;
import com.techstore.orderservice.service.DtoMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {

    @Mock private OrderRepository orderRepository;
    @Mock private ProductClient productClient;
    @Mock private CartClient cartClient;

    private OrderServiceImpl orderService;

    /** A user who exists only in user-service: identity is claims only. */
    private final AuthenticatedUser newCustomer =
            new AuthenticatedUser(999L, "new@techstore.lk", null, List.of("ROLE_CUSTOMER"));

    @BeforeEach
    void setUp() {
        orderService = new OrderServiceImpl(orderRepository, productClient, cartClient, new DtoMapper());
    }

    private CheckoutRequest checkout(DeliveryType delivery, PaymentMethod payment, List<CartItemRequest> items) {
        return new CheckoutRequest(
                "Kasun Perera", "+94771234567", "42 Galle Rd", "Colombo", "00300",
                delivery, payment, null, items);
    }

    private ProductClient.ReservedItem reserved(long id, String name, long unitPrice, int qty) {
        BigDecimal price = BigDecimal.valueOf(unitPrice);
        return new ProductClient.ReservedItem(
                id, name.toLowerCase().replace(' ', '-'), name, "SKU-" + id,
                "https://img/" + id + ".png", price, qty,
                price.multiply(BigDecimal.valueOf(qty)));
    }

    private void stubSave() {
        when(orderRepository.existsByOrderNumber(anyString())).thenReturn(false);
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> {
            Order order = inv.getArgument(0);
            if (order.getId() == null) {
                order.setId(77L);
            }
            Instant now = Instant.now();
            if (order.getCreatedAt() == null) {
                order.setCreatedAt(now);
            }
            order.setUpdatedAt(now);
            return order;
        });
    }

    @Test
    void checkout_addsFlatShippingBelow50k_cardStartsPaid_snapshotsFromJwt() {
        when(productClient.reserve(List.of(new InternalItem(11L, 1))))
                .thenReturn(List.of(reserved(11L, "Logitech Mouse", 20000, 1)));
        stubSave();

        OrderResponse res = orderService.placeOrder(newCustomer,
                checkout(DeliveryType.DELIVERY, PaymentMethod.CARD, List.of(new CartItemRequest(11L, 1))));

        assertEquals(OrderStatus.PENDING, res.status());
        assertEquals(PaymentStatus.PAID, res.paymentStatus());
        assertEquals(0, BigDecimal.valueOf(20000).compareTo(res.subtotal()));
        assertEquals(0, BigDecimal.valueOf(750).compareTo(res.shippingFee()));
        assertEquals(0, BigDecimal.valueOf(20750).compareTo(res.totalAmount()));
        assertTrue(res.orderNumber().startsWith("TS-"));
        // No name claim on the token: shipping name is the snapshot;
        // email is the token subject; userId is the claim.
        assertEquals(999L, res.userId());
        assertEquals("Kasun Perera", res.customerName());
        assertEquals("new@techstore.lk", res.customerEmail());
        assertEquals(11L, res.items().get(0).productId());
        assertEquals("Logitech Mouse", res.items().get(0).productName());
        // Monolith cleared the cart after every successful checkout.
        verify(cartClient).clearItems(999L);
        verify(productClient, never()).restore(anyList());
    }

    @Test
    void checkout_freeShippingAtOrAbove50kAndForPickup_codStartsPending() {
        when(productClient.reserve(anyList()))
                .thenReturn(List.of(reserved(10L, "MacBook Air", 320000, 1)));
        stubSave();

        OrderResponse big = orderService.placeOrder(newCustomer,
                checkout(DeliveryType.DELIVERY, PaymentMethod.COD, List.of(new CartItemRequest(10L, 1))));
        assertEquals(0, BigDecimal.ZERO.compareTo(big.shippingFee()));
        assertEquals(0, BigDecimal.valueOf(320000).compareTo(big.totalAmount()));
        assertEquals(PaymentStatus.PENDING, big.paymentStatus());

        reset(productClient);
        when(productClient.reserve(anyList()))
                .thenReturn(List.of(reserved(11L, "Logitech Mouse", 20000, 1)));
        OrderResponse pickup = orderService.placeOrder(newCustomer,
                checkout(DeliveryType.PICKUP, PaymentMethod.COD, List.of(new CartItemRequest(11L, 1))));
        assertEquals(0, BigDecimal.ZERO.compareTo(pickup.shippingFee()));
        assertEquals(0, BigDecimal.valueOf(20000).compareTo(pickup.totalAmount()));
    }

    @Test
    void checkout_withoutItems_usesCartServiceItems() {
        when(cartClient.getItems(999L)).thenReturn(List.of(new InternalItem(11L, 2)));
        when(productClient.reserve(List.of(new InternalItem(11L, 2))))
                .thenReturn(List.of(reserved(11L, "Logitech Mouse", 20000, 2)));
        stubSave();

        OrderResponse res = orderService.placeOrder(newCustomer,
                checkout(DeliveryType.DELIVERY, PaymentMethod.COD, null));

        assertEquals(0, BigDecimal.valueOf(40000).compareTo(res.subtotal()));
        assertEquals(0, BigDecimal.valueOf(750).compareTo(res.shippingFee()));
        verify(cartClient).clearItems(999L);
    }

    @Test
    void checkout_emptyCart_rejectedWithoutReserving() {
        when(cartClient.getItems(999L)).thenReturn(List.of());

        BadRequestException ex = assertThrows(BadRequestException.class, () ->
                orderService.placeOrder(newCustomer,
                        checkout(DeliveryType.DELIVERY, PaymentMethod.COD, List.of())));
        assertEquals("Cannot place an order with an empty cart.", ex.getMessage());
        verify(productClient, never()).reserve(anyList());
        verify(orderRepository, never()).save(any());
    }

    @Test
    void checkout_reserveFailure_createsNoOrderAndClearsNoCart() {
        when(productClient.reserve(anyList())).thenThrow(new DownstreamServiceException(
                HttpStatus.CONFLICT, "Insufficient stock for 'Logitech Mouse'. Available: 1"));

        DownstreamServiceException ex = assertThrows(DownstreamServiceException.class, () ->
                orderService.placeOrder(newCustomer,
                        checkout(DeliveryType.DELIVERY, PaymentMethod.COD, List.of(new CartItemRequest(11L, 5)))));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        verify(orderRepository, never()).save(any());
        verify(cartClient, never()).clearItems(anyLong());
    }

    @Test
    void checkout_saveFailureAfterReserve_restoresStock() {
        when(productClient.reserve(anyList()))
                .thenReturn(List.of(reserved(11L, "Logitech Mouse", 20000, 2)));
        when(orderRepository.existsByOrderNumber(anyString())).thenReturn(false);
        when(orderRepository.save(any(Order.class))).thenThrow(new RuntimeException("db down"));

        assertThrows(RuntimeException.class, () ->
                orderService.placeOrder(newCustomer,
                        checkout(DeliveryType.DELIVERY, PaymentMethod.COD, List.of(new CartItemRequest(11L, 2)))));

        verify(productClient).restore(List.of(new InternalItem(11L, 2)));
        verify(cartClient, never()).clearItems(anyLong());
    }

    @Test
    void checkout_clearCartFailure_doesNotFailCheckout() {
        when(productClient.reserve(anyList()))
                .thenReturn(List.of(reserved(11L, "Logitech Mouse", 20000, 1)));
        stubSave();
        doThrow(new DownstreamServiceException(HttpStatus.BAD_GATEWAY, "Cart service is unavailable."))
                .when(cartClient).clearItems(999L);

        OrderResponse res = orderService.placeOrder(newCustomer,
                checkout(DeliveryType.DELIVERY, PaymentMethod.COD, List.of(new CartItemRequest(11L, 1))));

        assertEquals(OrderStatus.PENDING, res.status());
        assertEquals(77L, res.id());
    }

    private Order existingOrder(OrderStatus status, PaymentStatus paymentStatus) {
        Order order = Order.builder()
                .id(50L).orderNumber("TS-2026-5001").userId(999L)
                .customerName("Kasun Perera").customerEmail("new@techstore.lk")
                .status(status).paymentMethod(PaymentMethod.CARD).paymentStatus(paymentStatus)
                .deliveryType(DeliveryType.DELIVERY)
                .subtotal(BigDecimal.valueOf(40000)).shippingFee(BigDecimal.valueOf(750))
                .totalAmount(BigDecimal.valueOf(40750))
                .shippingName("Kasun Perera").shippingPhone("077").shippingAddress("Rd")
                .shippingCity("Colombo").shippingPostalCode("00300")
                .createdAt(Instant.now()).updatedAt(Instant.now())
                .build();
        order.getItems().add(OrderItem.builder()
                .order(order).productId(11L).productName("Logitech Mouse").productSku("SKU-11")
                .productSlug("logitech-mouse").imageUrl("")
                .unitPrice(BigDecimal.valueOf(20000)).quantity(2)
                .lineTotal(BigDecimal.valueOf(40000)).build());
        return order;
    }

    @Test
    void cancel_pendingOrder_restoresStockAndRefunds() {
        Order order = existingOrder(OrderStatus.PENDING, PaymentStatus.PAID);
        when(orderRepository.findByOrderNumber("TS-2026-5001")).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        OrderResponse res = orderService.cancelOrder("TS-2026-5001", 999L, false);

        assertEquals(OrderStatus.CANCELLED, res.status());
        assertEquals(PaymentStatus.REFUNDED, res.paymentStatus());
        verify(productClient).restore(List.of(new InternalItem(11L, 2)));
    }

    @Test
    void cancel_nonPendingOrder_rejectedWithoutRestore() {
        Order order = existingOrder(OrderStatus.SHIPPED, PaymentStatus.PAID);
        when(orderRepository.findByOrderNumber("TS-2026-5001")).thenReturn(Optional.of(order));

        assertThrows(BadRequestException.class,
                () -> orderService.cancelOrder("TS-2026-5001", 999L, false));
        verify(productClient, never()).restore(anyList());
        verify(orderRepository, never()).save(any());
    }

    @Test
    void getOrderByNumber_blocksOtherCustomer() {
        Order order = existingOrder(OrderStatus.PENDING, PaymentStatus.PENDING);
        when(orderRepository.findByOrderNumber("TS-2026-5001")).thenReturn(Optional.of(order));

        assertThrows(AccessDeniedException.class,
                () -> orderService.getOrderByNumber("TS-2026-5001", 123L, false));
        // Admin may view any order.
        assertEquals("TS-2026-5001",
                orderService.getOrderByNumber("TS-2026-5001", 123L, true).orderNumber());
    }

    @Test
    void adminCancel_restoresStockAndRefunds_deliveredMarksPaid() {
        Order order = existingOrder(OrderStatus.CONFIRMED, PaymentStatus.PAID);
        when(orderRepository.findByOrderNumber("TS-2026-5001")).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        OrderResponse cancelled = orderService.updateOrderStatus(
                "TS-2026-5001", new OrderStatusUpdateRequest(OrderStatus.CANCELLED));
        assertEquals(OrderStatus.CANCELLED, cancelled.status());
        assertEquals(PaymentStatus.REFUNDED, cancelled.paymentStatus());
        verify(productClient).restore(List.of(new InternalItem(11L, 2)));

        // Cancelling an already-cancelled order must not restore twice.
        orderService.updateOrderStatus(
                "TS-2026-5001", new OrderStatusUpdateRequest(OrderStatus.CANCELLED));
        verify(productClient, times(1)).restore(anyList());

        Order codOrder = existingOrder(OrderStatus.SHIPPED, PaymentStatus.PENDING);
        when(orderRepository.findByOrderNumber("TS-2026-5002")).thenReturn(Optional.of(codOrder));
        OrderResponse delivered = orderService.updateOrderStatus(
                "TS-2026-5002", new OrderStatusUpdateRequest(OrderStatus.DELIVERED));
        assertEquals(OrderStatus.DELIVERED, delivered.status());
        assertEquals(PaymentStatus.PAID, delivered.paymentStatus());
    }

    @Test
    void dashboard_aggregatesOwnOrdersWithProductStats() {
        Order pending = existingOrder(OrderStatus.PENDING, PaymentStatus.PENDING);
        Order delivered = existingOrder(OrderStatus.DELIVERED, PaymentStatus.PAID);
        delivered.setId(51L);
        delivered.setOrderNumber("TS-2026-5002");
        delivered.setTotalAmount(BigDecimal.valueOf(100000));
        Order cancelled = existingOrder(OrderStatus.CANCELLED, PaymentStatus.REFUNDED);
        cancelled.setId(52L);
        cancelled.setOrderNumber("TS-2026-5003");
        cancelled.setTotalAmount(BigDecimal.valueOf(999999));

        when(orderRepository.findAllByOrderByCreatedAtDesc())
                .thenReturn(List.of(pending, delivered, cancelled));

        ProductResponse lowStock = new ProductResponse(
                11L, "SKU-11", "Logitech Mouse", "logitech-mouse", "Logitech",
                1L, "accessories", "Accessories", "short", "long",
                BigDecimal.valueOf(20000), null, 2, 5, 12, "", List.of(),
                java.util.Map.of(), false, false, false, true, 4.5, 10, Instant.now());
        when(productClient.getStats()).thenReturn(new ProductClient.ProductStats(
                42L, 3L, 1L, List.of(lowStock)));

        AdminDashboardResponse dashboard = orderService.getAdminDashboard();

        // Revenue excludes the cancelled order: 40750 + 100000.
        assertEquals(0, BigDecimal.valueOf(140750).compareTo(dashboard.totalRevenue()));
        assertEquals(3, dashboard.totalOrders());
        assertEquals(1, dashboard.pendingOrders());
        assertEquals(42, dashboard.totalProducts());
        assertEquals(3, dashboard.lowStockCount());
        assertEquals(1, dashboard.outOfStockCount());
        assertEquals(3, dashboard.recentOrders().size());
        assertEquals(1, dashboard.lowStockProducts().size());
        assertEquals("Logitech Mouse", dashboard.lowStockProducts().get(0).name());
    }

    @Test
    void dashboard_productServiceDown_propagates502() {
        when(orderRepository.findAllByOrderByCreatedAtDesc()).thenReturn(List.of());
        when(productClient.getStats()).thenThrow(new DownstreamServiceException(
                HttpStatus.BAD_GATEWAY, "Product service is unavailable. Please try again later."));

        DownstreamServiceException ex = assertThrows(DownstreamServiceException.class,
                () -> orderService.getAdminDashboard());
        assertEquals(HttpStatus.BAD_GATEWAY, ex.getStatus());
    }

    @Test
    void checkout_nameClaimWinsOverShippingName() {
        AuthenticatedUser named = new AuthenticatedUser(
                5L, "named@techstore.lk", "Real Name", List.of("ROLE_CUSTOMER"));
        when(productClient.reserve(anyList()))
                .thenReturn(List.of(reserved(11L, "Logitech Mouse", 20000, 1)));
        stubSave();

        OrderResponse res = orderService.placeOrder(named,
                checkout(DeliveryType.DELIVERY, PaymentMethod.COD, List.of(new CartItemRequest(11L, 1))));

        assertEquals("Real Name", res.customerName());
        ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(captor.capture());
        assertEquals("named@techstore.lk", captor.getValue().getCustomerEmail());
    }
}
