package com.techstore.api.service.impl;

import com.techstore.api.dto.request.CartItemRequest;
import com.techstore.api.dto.request.CheckoutRequest;
import com.techstore.api.dto.request.OrderStatusUpdateRequest;
import com.techstore.api.dto.response.AdminDashboardResponse;
import com.techstore.api.dto.response.OrderResponse;
import com.techstore.api.dto.response.ProductResponse;
import com.techstore.api.entity.*;
import com.techstore.api.exception.BadRequestException;
import com.techstore.api.exception.InsufficientStockException;
import com.techstore.api.exception.ResourceNotFoundException;
import com.techstore.api.repository.CartRepository;
import com.techstore.api.repository.OrderRepository;
import com.techstore.api.repository.ProductRepository;
import com.techstore.api.repository.UserRepository;
import com.techstore.api.service.DtoMapper;
import com.techstore.api.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Year;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private static final BigDecimal FREE_SHIPPING_THRESHOLD = BigDecimal.valueOf(50000);
    private static final BigDecimal FLAT_SHIPPING_FEE = BigDecimal.valueOf(750);

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final CartRepository cartRepository;
    private final DtoMapper dtoMapper;

    @Override
    @Transactional
    public OrderResponse placeOrder(Long userId, CheckoutRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        Cart userCart = cartRepository.findByUserId(userId).orElse(null);

        List<CartItemRequest> requestedItems = resolveRequestedItems(request.items(), userCart);
        if (requestedItems.isEmpty()) {
            throw new BadRequestException("Cannot place an order with an empty cart.");
        }

        Order order = Order.builder()
                .orderNumber(generateOrderNumber())
                .user(user)
                .status(OrderStatus.PENDING)
                .paymentMethod(request.paymentMethod())
                .paymentStatus(request.paymentMethod() == PaymentMethod.CARD ? PaymentStatus.PAID : PaymentStatus.PENDING)
                .deliveryType(request.deliveryType())
                .shippingName(request.shippingName().trim())
                .shippingPhone(request.shippingPhone().trim())
                .shippingAddress(request.shippingAddress().trim())
                .shippingCity(request.shippingCity().trim())
                .shippingPostalCode(request.shippingPostalCode().trim())
                .notes(request.notes())
                .build();

        BigDecimal subtotal = BigDecimal.ZERO;
        List<OrderItem> orderItems = new ArrayList<>();

        for (CartItemRequest reqItem : requestedItems) {
            Product product = productRepository.findByIdForUpdate(reqItem.productId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + reqItem.productId()));

            if (!product.isActive()) {
                throw new BadRequestException("Product '" + product.getName() + "' is no longer available.");
            }
            if (product.getStockQuantity() < reqItem.quantity()) {
                throw new InsufficientStockException(
                        "Insufficient stock for '" + product.getName() + "'. Available: " + product.getStockQuantity()
                );
            }

            product.setStockQuantity(product.getStockQuantity() - reqItem.quantity());
            productRepository.save(product);

            BigDecimal unitPrice = product.getEffectivePrice();
            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(reqItem.quantity()));
            subtotal = subtotal.add(lineTotal);

            String imageUrl = product.getImages().stream()
                    .filter(ProductImage::isPrimaryImage)
                    .map(ProductImage::getImageUrl)
                    .findFirst()
                    .orElse(product.getImages().isEmpty() ? "" : product.getImages().get(0).getImageUrl());

            orderItems.add(OrderItem.builder()
                    .order(order)
                    .product(product)
                    .productName(product.getName())
                    .productSku(product.getSku())
                    .productSlug(product.getSlug())
                    .imageUrl(imageUrl)
                    .unitPrice(unitPrice)
                    .quantity(reqItem.quantity())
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
        order.setItems(orderItems);

        Order savedOrder = orderRepository.save(order);

        if (userCart != null && !userCart.getItems().isEmpty()) {
            userCart.getItems().clear();
            cartRepository.save(userCart);
        }

        return dtoMapper.toOrderResponse(savedOrder);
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
    @Transactional
    public OrderResponse cancelOrder(String orderNumber, Long requesterId, boolean isAdmin) {
        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderNumber));
        enforceOwnership(order, requesterId, isAdmin);

        if (order.getStatus() != OrderStatus.PENDING) {
            throw new BadRequestException("Only orders with PENDING status can be cancelled.");
        }

        restoreStock(order);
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
    @Transactional
    public OrderResponse updateOrderStatus(String orderNumber, OrderStatusUpdateRequest request) {
        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderNumber));

        OrderStatus nextStatus = request.status();
        if (nextStatus == OrderStatus.CANCELLED && order.getStatus() != OrderStatus.CANCELLED) {
            restoreStock(order);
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
    @Transactional(readOnly = true)
    public AdminDashboardResponse getAdminDashboard() {
        List<Order> allOrders = orderRepository.findAllByOrderByCreatedAtDesc();
        List<Product> allProducts = productRepository.findAll();

        BigDecimal totalRevenue = allOrders.stream()
                .filter(o -> o.getStatus() != OrderStatus.CANCELLED)
                .map(Order::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long pendingOrders = allOrders.stream()
                .filter(o -> o.getStatus() == OrderStatus.PENDING)
                .count();

        long lowStockCount = allProducts.stream()
                .filter(p -> p.getStockQuantity() > 0 && p.getStockQuantity() <= p.getLowStockThreshold())
                .count();

        long outOfStockCount = allProducts.stream()
                .filter(p -> p.getStockQuantity() == 0)
                .count();

        List<OrderResponse> recentOrders = allOrders.stream()
                .limit(6)
                .map(dtoMapper::toOrderResponse)
                .toList();

        List<ProductResponse> lowStockProducts = allProducts.stream()
                .filter(p -> p.getStockQuantity() <= p.getLowStockThreshold())
                .sorted(Comparator.comparingInt(Product::getStockQuantity))
                .map(dtoMapper::toProductResponse)
                .toList();

        return new AdminDashboardResponse(
                totalRevenue,
                allOrders.size(),
                pendingOrders,
                allProducts.size(),
                lowStockCount,
                outOfStockCount,
                recentOrders,
                lowStockProducts
        );
    }

    private List<CartItemRequest> resolveRequestedItems(List<CartItemRequest> explicitItems, Cart userCart) {
        if (explicitItems != null && !explicitItems.isEmpty()) {
            return explicitItems;
        }
        if (userCart == null || userCart.getItems().isEmpty()) {
            return List.of();
        }
        return userCart.getItems().stream()
                .map(item -> new CartItemRequest(item.getProduct().getId(), item.getQuantity()))
                .toList();
    }

    private void enforceOwnership(Order order, Long requesterId, boolean isAdmin) {
        if (!isAdmin && !order.getUser().getId().equals(requesterId)) {
            throw new AccessDeniedException("You are not authorized to access this order.");
        }
    }

    private void restoreStock(Order order) {
        for (OrderItem item : order.getItems()) {
            if (item.getProduct() != null) {
                Product product = productRepository.findByIdForUpdate(item.getProduct().getId())
                        .orElse(null);
                if (product != null) {
                    product.setStockQuantity(product.getStockQuantity() + item.getQuantity());
                    productRepository.save(product);
                }
            }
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
