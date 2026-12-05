package com.techstore.api.service.impl;

import com.techstore.api.dto.request.CartItemRequest;
import com.techstore.api.dto.request.CheckoutRequest;
import com.techstore.api.dto.response.OrderResponse;
import com.techstore.api.entity.*;
import com.techstore.api.exception.InsufficientStockException;
import com.techstore.api.repository.CartRepository;
import com.techstore.api.repository.OrderRepository;
import com.techstore.api.repository.ProductRepository;
import com.techstore.api.repository.UserRepository;
import com.techstore.api.service.DtoMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {

    @Mock private OrderRepository orderRepository;
    @Mock private ProductRepository productRepository;
    @Mock private UserRepository userRepository;
    @Mock private CartRepository cartRepository;

    private OrderServiceImpl orderService;
    private User customer;
    private Product laptop;
    private Product mouse;

    @BeforeEach
    void setUp() {
        orderService = new OrderServiceImpl(orderRepository, productRepository, userRepository, cartRepository, new DtoMapper());
        customer = User.builder().id(1L).fullName("Kasun").email("kasun@techstore.lk").phone("+94771234567").build();
        Category cat = Category.builder().id(1L).name("Tech").slug("laptops").build();

        laptop = Product.builder()
                .id(10L).sku("TS-LAP").name("MacBook Air").slug("macbook-air").brand("Apple").category(cat)
                .shortDescription("M3").description("M3").price(BigDecimal.valueOf(350000))
                .discountPrice(BigDecimal.valueOf(320000)).stockQuantity(5).active(true).build();

        mouse = Product.builder()
                .id(11L).sku("TS-MSE").name("Logitech Mouse").slug("mouse").brand("Logitech").category(cat)
                .shortDescription("Mouse").description("Mouse").price(BigDecimal.valueOf(20000))
                .stockQuantity(4).active(true).build();
    }

    @Test
    void placeOrder_deductsStockAndAppliesFreeShippingAbove50k() {
        CheckoutRequest req = new CheckoutRequest(
                "Kasun Perera", "+94771234567", "42 Galle Rd", "Colombo", "00300",
                DeliveryType.DELIVERY, PaymentMethod.COD, null,
                List.of(new CartItemRequest(10L, 1))
        );

        when(userRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.empty());
        when(orderRepository.existsByOrderNumber(anyString())).thenReturn(false);
        when(productRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(laptop));
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> {
            Order o = inv.getArgument(0);
            o.setId(99L);
            return o;
        });

        OrderResponse res = orderService.placeOrder(1L, req);

        assertEquals(OrderStatus.PENDING, res.status());
        assertEquals(0, BigDecimal.valueOf(320000).compareTo(res.subtotal()));
        assertEquals(0, BigDecimal.ZERO.compareTo(res.shippingFee()));
        assertEquals(0, BigDecimal.valueOf(320000).compareTo(res.totalAmount()));
        assertEquals(4, laptop.getStockQuantity());
    }

    @Test
    void placeOrder_addsFlatShippingBelow50kAndRejectsInsufficientStock() {
        CheckoutRequest validSmallOrder = new CheckoutRequest(
                "Kasun", "+9477", "Road", "Kandy", "20000",
                DeliveryType.DELIVERY, PaymentMethod.CARD, null,
                List.of(new CartItemRequest(11L, 1))
        );

        when(userRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.empty());
        when(orderRepository.existsByOrderNumber(anyString())).thenReturn(false);
        when(productRepository.findByIdForUpdate(11L)).thenReturn(Optional.of(mouse));
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        OrderResponse smallRes = orderService.placeOrder(1L, validSmallOrder);
        assertEquals(0, BigDecimal.valueOf(750).compareTo(smallRes.shippingFee()));
        assertEquals(0, BigDecimal.valueOf(20750).compareTo(smallRes.totalAmount()));
        assertEquals(PaymentStatus.PAID, smallRes.paymentStatus());

        CheckoutRequest tooMany = new CheckoutRequest(
                "Kasun", "+9477", "Road", "Kandy", "20000",
                DeliveryType.DELIVERY, PaymentMethod.COD, null,
                List.of(new CartItemRequest(11L, 10))
        );
        assertThrows(InsufficientStockException.class, () -> orderService.placeOrder(1L, tooMany));
    }

    @Test
    void getOrderByNumber_blocksUnauthorizedCustomerAndCancelRestoresStock() {
        Order order = Order.builder()
                .id(50L).orderNumber("TS-2026-5001").user(customer).status(OrderStatus.PENDING)
                .paymentMethod(PaymentMethod.COD).paymentStatus(PaymentStatus.PENDING)
                .deliveryType(DeliveryType.DELIVERY).subtotal(BigDecimal.valueOf(20000))
                .shippingFee(BigDecimal.valueOf(750)).totalAmount(BigDecimal.valueOf(20750))
                .shippingName("Kasun").shippingPhone("077").shippingAddress("Rd").shippingCity("Colombo")
                .shippingPostalCode("00300")
                .items(List.of(OrderItem.builder().product(mouse).productName("Mouse").productSku("TS-MSE")
                        .unitPrice(BigDecimal.valueOf(20000)).quantity(2).lineTotal(BigDecimal.valueOf(40000)).build()))
                .build();

        when(orderRepository.findByOrderNumber("TS-2026-5001")).thenReturn(Optional.of(order));
        when(productRepository.findByIdForUpdate(11L)).thenReturn(Optional.of(mouse));
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThrows(AccessDeniedException.class,
                () -> orderService.getOrderByNumber("TS-2026-5001", 999L, false));

        OrderResponse cancelled = orderService.cancelOrder("TS-2026-5001", 1L, false);
        assertEquals(OrderStatus.CANCELLED, cancelled.status());
        assertEquals(6, mouse.getStockQuantity());
    }
}
