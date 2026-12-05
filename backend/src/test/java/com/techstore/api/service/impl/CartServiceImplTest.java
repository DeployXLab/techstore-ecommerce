package com.techstore.api.service.impl;

import com.techstore.api.dto.request.CartItemRequest;
import com.techstore.api.dto.request.UpdateCartItemRequest;
import com.techstore.api.dto.response.CartResponse;
import com.techstore.api.entity.Cart;
import com.techstore.api.entity.Category;
import com.techstore.api.entity.Product;
import com.techstore.api.entity.User;
import com.techstore.api.exception.InsufficientStockException;
import com.techstore.api.repository.CartRepository;
import com.techstore.api.repository.ProductRepository;
import com.techstore.api.repository.UserRepository;
import com.techstore.api.service.DtoMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CartServiceImplTest {

    @Mock private CartRepository cartRepository;
    @Mock private ProductRepository productRepository;
    @Mock private UserRepository userRepository;

    private CartServiceImpl cartService;
    private User user;
    private Cart cart;
    private Product product;

    @BeforeEach
    void setUp() {
        cartService = new CartServiceImpl(cartRepository, productRepository, userRepository, new DtoMapper());
        user = User.builder().id(1L).fullName("Kasun").email("kasun@techstore.lk").phone("077").build();
        cart = Cart.builder().id(10L).user(user).build();
        Category cat = Category.builder().id(1L).name("Accessories").slug("computer-accessories").build();
        product = Product.builder()
                .id(100L)
                .sku("TS-ACC-01")
                .name("MX Master 3S")
                .slug("mx-master-3s")
                .brand("Logitech")
                .category(cat)
                .shortDescription("Mouse")
                .description("Wireless Mouse")
                .price(BigDecimal.valueOf(35000))
                .stockQuantity(3)
                .active(true)
                .build();
    }

    @Test
    void addItem_andUpdateQuantity_calculatesSubtotalCorrectly() {
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));
        when(productRepository.findByIdAndActiveTrue(100L)).thenReturn(Optional.of(product));
        when(cartRepository.save(any(Cart.class))).thenAnswer(inv -> inv.getArgument(0));

        CartResponse afterAdd = cartService.addItem(1L, new CartItemRequest(100L, 2));
        assertEquals(2, afterAdd.totalItems());
        assertEquals(0, BigDecimal.valueOf(70000).compareTo(afterAdd.subtotal()));

        CartResponse afterRemove = cartService.updateItemQuantity(1L, 100L, new UpdateCartItemRequest(0));
        assertEquals(0, afterRemove.totalItems());
        assertEquals(0, BigDecimal.ZERO.compareTo(afterRemove.subtotal()));
    }

    @Test
    void addItem_throwsInsufficientStockWhenQuantityExceedsStock() {
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));
        when(productRepository.findByIdAndActiveTrue(100L)).thenReturn(Optional.of(product));

        assertThrows(InsufficientStockException.class, () -> cartService.addItem(1L, new CartItemRequest(100L, 5)));
    }
}
