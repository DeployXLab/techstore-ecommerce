package com.techstore.orderservice.service.impl;

import com.techstore.orderservice.client.CartClient;
import com.techstore.orderservice.client.InternalItem;
import com.techstore.orderservice.client.ProductClient;
import com.techstore.orderservice.dto.request.CheckoutRequest;
import com.techstore.orderservice.dto.request.OrderStatusUpdateRequest;
import com.techstore.orderservice.dto.response.AdminDashboardResponse;
import com.techstore.orderservice.dto.response.OrderResponse;
import com.techstore.orderservice.entity.DeliveryType;
import com.techstore.orderservice.entity.Order;
import com.techstore.orderservice.entity.OrderItem;
import com.techstore.orderservice.entity.OrderStatus;
import com.techstore.orderservice.entity.PaymentMethod;
import com.techstore.orderservice.entity.PaymentStatus;
import com.techstore.orderservice.exception.BadRequestException;
import com.techstore.orderservice.exception.ResourceNotFoundException;
import com.techstore.orderservice.repository.OrderRepository;
import com.techstore.orderservice.security.AuthenticatedUser;
import com.techstore.orderservice.service.DtoMapper;
import com.techstore.orderservice.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Year;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Order rules are the monolith's, unchanged:
 * - shipping is free for PICKUP or subtotal >= 50000, else a flat 750
 * - new orders are PENDING; CARD orders start PAID, others PENDING
 * - order numbers look like TS-2026-1234
 * - customers can cancel only PENDING orders; cancelling restores
 *   stock and refunds a PAID payment
 * - admin status changes accept any transition (as the monolith
 *   did); moving to CANCELLED restores stock + refunds, moving to
 *   DELIVERED marks the payment PAID
 * - the cart is cleared after every successful checkout, whether the
 *   items came from the cart or were sent explicitly (monolith
 *   behaviour)
 *
 * What changed is only where the data lives: identity comes from JWT
 * claims, stock is reserved/restored via product-service, and the
 * cart is read/cleared via cart-service. Checkout is therefore a
 * small saga rather than one database transaction:
 * reserve stock -> save order -> clear cart. If saving the order
 * fails after reserving, the stock is restored. If clearing the
 * cart fails after the order exists, checkout still succeeds (the
 * order is real; a stale cart can be cleared by the customer) and
 * the failure is logged.
 */
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderServiceImpl.class);

    private static final BigDecimal FREE_SHIPPING_THRESHOLD = BigDecimal.valueOf(50000);
    private static final BigDecimal FLAT_SHIPPING_FEE = BigDecimal.valueOf(750);

    private final OrderRepository orderRepository;
    private final ProductClient productClient;
    private final CartClient cartClient;
    private final DtoMapper dtoMapper;

    @Override
    public OrderResponse placeOrder(AuthenticatedUser user, CheckoutRequest request) {
        List<InternalItem> requestedItems = resolveRequestedItems(user.id(), request);
        if (requestedItems.isEmpty()) {
            throw new BadRequestException("Cannot place an order with an empty cart.");
        }

        // Reserve first: if product-service rejects (insufficient
        // stock, unknown/inactive product, unavailable) no order is
        // created and nothing needs compensating.
        List<ProductClient.ReservedItem> reservedItems = productClient.reserve(requestedItems);

        Order savedOrder;
        try {
            savedOrder = orderRepository.save(buildOrder(user, request, reservedItems));
        } catch (RuntimeException ex) {
            // Order creation failed after stock was reserved: put the
            // stock back so it is not lost, then surface the failure.
            restoreQuietly(reservedItems, "checkout rollback");
            throw ex;
        }

        OrderResponse response = dtoMapper.toOrderResponse(savedOrder);

        // Monolith cleared the cart after every successful checkout,
        // even when items were sent explicitly. Keep that, but never
        // fail a completed checkout because cart-service hiccuped.
        try {
            cartClient.clearItems(user.id());
        } catch (RuntimeException ex) {
            log.warn("Order {} created but clearing cart for user {} failed: {}",
                    savedOrder.getOrderNumber(), user.id(), ex.getMessage());
        }

        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderResponse> getCustomerOrders(Long userId) {
        return orderRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(dtoMapper::toOrderResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long orderId, Long requesterId, boolean isAdmin) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + orderId));
        enforceOwnership(order, requesterId, isAdmin);
        return dtoMapper.toOrderResponse(order);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getOrderByNumber(String orderNumber, Long requesterId, boolean isAdmin) {
        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderNumber));
        enforceOwnership(order, requesterId, isAdmin);
        return dtoMapper.toOrderResponse(order);
    }

    @Override
    public OrderResponse cancelOrder(String orderNumber, Long requesterId, boolean isAdmin) {
        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderNumber));
        enforceOwnership(order, requesterId, isAdmin);

        if (order.getStatus() != OrderStatus.PENDING) {
            throw new BadRequestException("Only orders with PENDING status can be cancelled.");
        }

        // Restore stock before marking cancelled: if product-service
        // is unavailable the order stays PENDING and the customer can
        // retry, instead of a cancelled order with stock never freed.
        productClient.restore(toInternalItems(order));
        order.setStatus(OrderStatus.CANCELLED);
        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            order.setPaymentStatus(PaymentStatus.REFUNDED);
        }

        return dtoMapper.toOrderResponse(orderRepository.save(order));
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderResponse> getAllOrders() {
        return orderRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(dtoMapper::toOrderResponse)
                .toList();
    }

    @Override
    public OrderResponse updateOrderStatus(String orderNumber, OrderStatusUpdateRequest request) {
        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderNumber));

        // Same transitions/side effects as the monolith: any status
        // may be set; cancelling (from a non-cancelled state)
        // restores stock and refunds a PAID payment; DELIVERED marks
        // the payment PAID.
        OrderStatus nextStatus = request.status();
        if (nextStatus == OrderStatus.CANCELLED && order.getStatus() != OrderStatus.CANCELLED) {
            productClient.restore(toInternalItems(order));
            if (order.getPaymentStatus() == PaymentStatus.PAID) {
                order.setPaymentStatus(PaymentStatus.REFUNDED);
            }
        }
        if (nextStatus == OrderStatus.DELIVERED) {
            order.setPaymentStatus(PaymentStatus.PAID);
        }

        order.setStatus(nextStatus);
        return dtoMapper.toOrderResponse(orderRepository.save(order));
    }

    @Override
    public AdminDashboardResponse getAdminDashboard() {
        // No @Transactional: the product-stats HTTP call must not hold
        // a database connection/transaction open. Order items are
        // EAGER, so mapping after the repository call is safe.
        List<Order> allOrders = orderRepository.findAllByOrderByCreatedAtDesc();

        BigDecimal totalRevenue = allOrders.stream()
                .filter(o -> o.getStatus() != OrderStatus.CANCELLED)
                .map(Order::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long pendingOrders = allOrders.stream()
                .filter(o -> o.getStatus() == OrderStatus.PENDING)
                .count();

        List<OrderResponse> recentOrders = allOrders.stream()
                .limit(6)
                .map(dtoMapper::toOrderResponse)
                .toList();

        // Product figures live in product-service now. If it is
        // unavailable this throws DownstreamServiceException (502)
        // rather than showing invented numbers.
        ProductClient.ProductStats stats = productClient.getStats();

        return new AdminDashboardResponse(
                totalRevenue,
                allOrders.size(),
                pendingOrders,
                stats.totalProducts(),
                stats.lowStockCount(),
                stats.outOfStockCount(),
                recentOrders,
                stats.lowStockProducts()
        );
    }

    private Order buildOrder(AuthenticatedUser user, CheckoutRequest request,
                             List<ProductClient.ReservedItem> reservedItems) {
        String shippingName = request.shippingName().trim();
        // Customer snapshot from JWT claims only. user-service tokens
        // carry no name claim today, so fall back to the checkout
        // shipping name; the email is the token subject.
        String customerName = (user.name() != null && !user.name().isBlank())
                ? user.name().trim()
                : shippingName;

        Order order = Order.builder()
                .orderNumber(generateOrderNumber())
                .userId(user.id())
                .customerName(customerName)
                .customerEmail(user.email())
                .status(OrderStatus.PENDING)
                .paymentMethod(request.paymentMethod())
                .paymentStatus(request.paymentMethod() == PaymentMethod.CARD ? PaymentStatus.PAID : PaymentStatus.PENDING)
                .deliveryType(request.deliveryType())
                .shippingName(shippingName)
                .shippingPhone(request.shippingPhone().trim())
                .shippingAddress(request.shippingAddress().trim())
                .shippingCity(request.shippingCity().trim())
                .shippingPostalCode(request.shippingPostalCode().trim())
                .notes(request.notes())
                .build();

        BigDecimal subtotal = BigDecimal.ZERO;
        for (ProductClient.ReservedItem reserved : reservedItems) {
            int quantity = reserved.quantity() == null ? 0 : reserved.quantity();
            BigDecimal unitPrice = reserved.unitPrice() == null ? BigDecimal.ZERO : reserved.unitPrice();
            // Recompute the line total from unit price x quantity so
            // the stored order is internally consistent.
            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(quantity));
            subtotal = subtotal.add(lineTotal);

            order.getItems().add(OrderItem.builder()
                    .order(order)
                    .productId(reserved.productId())
                    .productName(reserved.name())
                    .productSku(reserved.sku())
                    .productSlug(reserved.slug())
                    .imageUrl(reserved.imageUrl() == null ? "" : reserved.imageUrl())
                    .unitPrice(unitPrice)
                    .quantity(quantity)
                    .lineTotal(lineTotal)
                    .build());
        }

        BigDecimal shippingFee = (request.deliveryType() == DeliveryType.PICKUP
                || subtotal.compareTo(FREE_SHIPPING_THRESHOLD) >= 0)
                ? BigDecimal.ZERO
                : FLAT_SHIPPING_FEE;

        order.setSubtotal(subtotal);
        order.setShippingFee(shippingFee);
        order.setTotalAmount(subtotal.add(shippingFee));
        return order;
    }

    private List<InternalItem> resolveRequestedItems(Long userId, CheckoutRequest request) {
        if (request.items() != null && !request.items().isEmpty()) {
            return request.items().stream()
                    .map(item -> new InternalItem(item.productId(), item.quantity()))
                    .toList();
        }
        List<InternalItem> cartItems = cartClient.getItems(userId);
        return cartItems == null ? List.of() : cartItems;
    }

    private List<InternalItem> toInternalItems(Order order) {
        return order.getItems().stream()
                .map(item -> new InternalItem(item.getProductId(), item.getQuantity()))
                .toList();
    }

    private void restoreQuietly(List<ProductClient.ReservedItem> reservedItems, String context) {
        try {
            productClient.restore(reservedItems.stream()
                    .map(item -> new InternalItem(item.productId(), item.quantity()))
                    .toList());
        } catch (RuntimeException restoreEx) {
            // Never mask the original failure; log loudly because the
            // reserved stock now needs manual reconciliation.
            log.error("Failed to restore reserved stock during {}: {}", context, restoreEx.getMessage());
        }
    }

    private void enforceOwnership(Order order, Long requesterId, boolean isAdmin) {
        if (!isAdmin && !order.getUserId().equals(requesterId)) {
            throw new AccessDeniedException("You are not authorized to access this order.");
        }
    }

    private String generateOrderNumber() {
        String candidate;
        do {
            int rand = ThreadLocalRandom.current().nextInt(1000, 9999);
            candidate = "TS-" + Year.now().getValue() + "-" + rand;
        } while (orderRepository.existsByOrderNumber(candidate));
        return candidate;
    }
}
