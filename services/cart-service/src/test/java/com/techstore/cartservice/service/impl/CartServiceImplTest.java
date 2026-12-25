package com.techstore.cartservice.service.impl;

import com.techstore.cartservice.client.ProductClient;
import com.techstore.cartservice.dto.request.CartItemRequest;
import com.techstore.cartservice.dto.request.UpdateCartItemRequest;
import com.techstore.cartservice.dto.response.CartResponse;
import com.techstore.cartservice.dto.response.ProductResponse;
import com.techstore.cartservice.entity.Cart;
import com.techstore.cartservice.entity.CartItem;
import com.techstore.cartservice.exception.InsufficientStockException;
import com.techstore.cartservice.exception.ResourceNotFoundException;
import com.techstore.cartservice.repository.CartRepository;
import com.techstore.cartservice.service.DtoMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CartServiceImplTest {

    @Mock private CartRepository cartRepository;
    @Mock private ProductClient productClient;

    private CartServiceImpl cartService;
    private Cart cart;

    static ProductResponse product(long id, String price, String discount, int stock, boolean active) {
        return new ProductResponse(id, "SKU-" + id, "Product " + id, "product-" + id, "Brand",
                1L, "cat", "Category", "short", "desc",
                new BigDecimal(price), discount == null ? null : new BigDecimal(discount),
                stock, 5, 12, "img.jpg", List.of(), Map.of(),
                false, false, false, active, 4.5, 10, Instant.now());
    }

    @BeforeEach
    void setUp() {
        cartService = new CartServiceImpl(cartRepository, productClient, new DtoMapper());
        cart = Cart.builder().id(1L).userId(7L).updatedAt(Instant.now()).build();
        lenient().when(cartRepository.findByUserId(7L)).thenReturn(Optional.of(cart));
        lenient().when(cartRepository.save(any(Cart.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private CartItem item(long id, long productId, int qty) {
        return CartItem.builder().id(id).cart(cart).productId(productId).quantity(qty).build();
    }

    @Test
    void getCart_usesDiscountPriceForLineTotalAndSubtotal() {
        cart.getItems().add(item(1L, 2L, 3));   // 100 -> discount 80
        cart.getItems().add(item(2L, 3L, 2));   // 50, no discount
        when(productClient.getProducts(anyCollection())).thenReturn(List.of(
                product(2L, "100.00", "80.00", 10, true),
                product(3L, "50.00", null, 10, true)));

        CartResponse res = cartService.getCart(7L);

        assertEquals(5, res.totalItems());
        assertEquals(new BigDecimal("240.00"), res.items().get(0).lineTotal());
        assertEquals(new BigDecimal("100.00"), res.items().get(1).lineTotal());
        assertEquals(new BigDecimal("340.00"), res.subtotal());
    }

    @Test
    void getCart_excludesMissingAndInactiveFromTotalsButKeepsRows() {
        cart.getItems().add(item(1L, 2L, 1));
        cart.getItems().add(item(2L, 3L, 4));   // inactive now
        cart.getItems().add(item(3L, 4L, 9));   // deleted from product-service
        when(productClient.getProducts(anyCollection())).thenReturn(List.of(
                product(2L, "10.00", null, 10, true),
                product(3L, "10.00", null, 10, false)));

        CartResponse res = cartService.getCart(7L);

        assertEquals(1, res.items().size());
        assertEquals(1, res.totalItems());
        assertEquals(new BigDecimal("10.00"), res.subtotal());
        assertEquals(3, cart.getItems().size(), "stored rows must not be deleted");
    }

    @Test
    void addItem_mergesQuantityAndValidatesStockAgainstMergedTotal() {
        cart.getItems().add(item(1L, 2L, 4));
        when(productClient.getProducts(anyCollection()))
                .thenReturn(List.of(product(2L, "10.00", null, 5, true)));

        InsufficientStockException ex = assertThrows(InsufficientStockException.class,
                () -> cartService.addItem(7L, new CartItemRequest(2L, 2)));
        assertEquals("Only 5 unit(s) available for 'Product 2'.", ex.getMessage());
    }

    @Test
    void addItem_rejectsOverflowWithoutChangingCart() {
        CartItem existing = item(1L, 2L, 1);
        cart.getItems().add(existing);
        when(productClient.getProducts(anyCollection())).thenReturn(List.of(
                product(2L, "1.00", null, Integer.MAX_VALUE, true)));

        InsufficientStockException ex = assertThrows(InsufficientStockException.class,
                () -> cartService.addItem(7L, new CartItemRequest(2L, Integer.MAX_VALUE)));

        assertEquals("Only 2147483647 unit(s) available for 'Product 2'.", ex.getMessage());
        assertEquals(1, existing.getQuantity());
        verify(cartRepository, never()).save(any());
    }

    @Test
    void addItem_acceptsMergedQuantityAtIntegerLimit() {
        cart.getItems().add(item(1L, 2L, Integer.MAX_VALUE - 1));
        when(productClient.getProducts(anyCollection())).thenReturn(List.of(
                product(2L, "1.00", null, Integer.MAX_VALUE, true)));

        CartResponse result = cartService.addItem(7L, new CartItemRequest(2L, 1));

        assertEquals(1, result.items().size());
        assertEquals(Integer.MAX_VALUE, result.items().get(0).quantity());
        assertEquals(Integer.MAX_VALUE, result.totalItems());
    }

    @Test
    void addItem_missingOrInactiveProductIs404() {
        when(productClient.getProducts(anyCollection())).thenReturn(List.of());
        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                () -> cartService.addItem(7L, new CartItemRequest(99L, 1)));
        assertEquals("Product not found.", ex.getMessage());

        when(productClient.getProducts(anyCollection()))
                .thenReturn(List.of(product(5L, "10.00", null, 5, false)));
        assertThrows(ResourceNotFoundException.class,
                () -> cartService.addItem(7L, new CartItemRequest(5L, 1)));
    }

    @Test
    void addItem_newItemWithinStockIsStored() {
        when(productClient.getProducts(anyCollection()))
                .thenReturn(List.of(product(2L, "10.00", null, 5, true)));
        CartResponse res = cartService.addItem(7L, new CartItemRequest(2L, 2));
        assertEquals(1, cart.getItems().size());
        assertEquals(2, res.totalItems());
        assertEquals(new BigDecimal("20.00"), res.subtotal());
    }

    @Test
    void updateItemQuantity_overStockIs422AndZeroRemoves() {
        cart.getItems().add(item(1L, 2L, 1));
        when(productClient.getProducts(anyCollection()))
                .thenReturn(List.of(product(2L, "10.00", null, 3, true)));
        assertThrows(InsufficientStockException.class,
                () -> cartService.updateItemQuantity(7L, 2L, new UpdateCartItemRequest(4)));

        CartResponse res = cartService.updateItemQuantity(7L, 2L, new UpdateCartItemRequest(0));
        assertTrue(cart.getItems().isEmpty());
        assertEquals(0, res.totalItems());
    }

    @Test
    void removeItem_notInCartIs404() {
        assertThrows(ResourceNotFoundException.class, () -> cartService.removeItem(7L, 42L));
    }

    @Test
    void internalItems_returnsRawStoredItemsAndClearEmpties() {
        cart.getItems().add(item(1L, 2L, 3));
        var res = cartService.getInternalItems(7L);
        assertEquals(7L, res.userId());
        assertEquals(1, res.items().size());
        assertEquals(2L, res.items().get(0).productId());
        assertEquals(3, res.items().get(0).quantity());
        // No product-service call for the internal raw view.
        verify(productClient, never()).getProducts(anyCollection());

        cartService.clearCart(7L);
        assertTrue(cart.getItems().isEmpty());
    }

    @Test
    void internalItems_noCartReturnsEmptyAndClearIsNoOp() {
        when(cartRepository.findByUserId(123L)).thenReturn(Optional.empty());
        assertTrue(cartService.getInternalItems(123L).items().isEmpty());
        assertDoesNotThrow(() -> cartService.clearCart(123L));
    }
}
