package com.techstore.cartservice.service.impl;

import com.techstore.cartservice.client.ProductClient;
import com.techstore.cartservice.dto.request.CartItemRequest;
import com.techstore.cartservice.dto.request.UpdateCartItemRequest;
import com.techstore.cartservice.dto.response.CartResponse;
import com.techstore.cartservice.dto.response.InternalCartItemsResponse;
import com.techstore.cartservice.dto.response.ProductResponse;
import com.techstore.cartservice.entity.Cart;
import com.techstore.cartservice.entity.CartItem;
import com.techstore.cartservice.exception.InsufficientStockException;
import com.techstore.cartservice.exception.ResourceNotFoundException;
import com.techstore.cartservice.repository.CartRepository;
import com.techstore.cartservice.service.CartService;
import com.techstore.cartservice.service.DtoMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CartServiceImpl implements CartService {

    private final CartRepository cartRepository;
    private final ProductClient productClient;
    private final DtoMapper dtoMapper;

    @Override
    @Transactional
    public CartResponse getCart(Long userId) {
        return toResponse(getOrCreateCart(userId));
    }

    @Override
    @Transactional
    public CartResponse addItem(Long userId, CartItemRequest request) {
        Cart cart = getOrCreateCart(userId);
        ProductResponse product = requireActiveProduct(request.productId());

        Optional<CartItem> existingOpt = findItem(cart, product.id());
        long mergedQty = (long) existingOpt.map(CartItem::getQuantity).orElse(0) + request.quantity();
        requireStock(product, mergedQty);
        int desiredQty = Math.toIntExact(mergedQty);

        if (existingOpt.isPresent()) {
            existingOpt.get().setQuantity(desiredQty);
        } else {
            cart.getItems().add(CartItem.builder()
                    .cart(cart)
                    .productId(product.id())
                    .quantity(desiredQty)
                    .build());
        }
        return toResponse(cartRepository.save(cart));
    }

    @Override
    @Transactional
    public CartResponse updateItemQuantity(Long userId, Long productId, UpdateCartItemRequest request) {
        Cart cart = getOrCreateCart(userId);
        CartItem item = findItem(cart, productId)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found in cart."));

        if (request.quantity() == 0) {
            // Monolith behavior: quantity 0 removes, no product/stock check,
            // so a now-missing/inactive product can always be removed.
            cart.getItems().remove(item);
            return toResponse(cartRepository.save(cart));
        }

        ProductResponse product = requireActiveProduct(productId);
        requireStock(product, request.quantity());
        item.setQuantity(request.quantity());
        return toResponse(cartRepository.save(cart));
    }

    @Override
    @Transactional
    public CartResponse removeItem(Long userId, Long productId) {
        Cart cart = getOrCreateCart(userId);
        boolean removed = cart.getItems().removeIf(i -> i.getProductId().equals(productId));
        if (!removed) {
            throw new ResourceNotFoundException("Item not found in cart.");
        }
        return toResponse(cartRepository.save(cart));
    }

    @Override
    @Transactional
    public void clearCart(Long userId) {
        cartRepository.findByUserId(userId).ifPresent(cart -> {
            cart.getItems().clear();
            cartRepository.save(cart);
        });
    }

    @Override
    @Transactional(readOnly = true)
    public InternalCartItemsResponse getInternalItems(Long userId) {
        List<InternalCartItemsResponse.Item> items = cartRepository.findByUserId(userId)
                .map(cart -> cart.getItems().stream()
                        .map(i -> new InternalCartItemsResponse.Item(i.getProductId(), i.getQuantity()))
                        .toList())
                .orElseGet(List::of);
        return new InternalCartItemsResponse(userId, items);
    }

    // --- helpers ---

    private Cart getOrCreateCart(Long userId) {
        // No user lookup: the JWT was issued by user-service, userId is trusted.
        return cartRepository.findByUserId(userId)
                .orElseGet(() -> cartRepository.save(Cart.builder().userId(userId).build()));
    }

    private Optional<CartItem> findItem(Cart cart, Long productId) {
        return cart.getItems().stream()
                .filter(i -> i.getProductId().equals(productId))
                .findFirst();
    }

    /** Missing and inactive both 404 "Product not found." (monolith add behavior). */
    private ProductResponse requireActiveProduct(Long productId) {
        return productClient.getProducts(List.of(productId)).stream()
                .filter(p -> p.id() != null && p.id().equals(productId) && p.active())
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Product not found."));
    }

    private void requireStock(ProductResponse product, long desiredQty) {
        if (product.stockQuantity() < desiredQty) {
            throw new InsufficientStockException(
                    "Only " + product.stockQuantity() + " unit(s) available for '" + product.name() + "'.");
        }
    }

    private CartResponse toResponse(Cart cart) {
        if (cart.getItems().isEmpty()) {
            return dtoMapper.toCartResponse(cart, Map.of());
        }
        List<Long> productIds = cart.getItems().stream().map(CartItem::getProductId).distinct().toList();
        Map<Long, ProductResponse> byId = productClient.getProducts(productIds).stream()
                .filter(p -> p.id() != null)
                .collect(Collectors.toMap(ProductResponse::id, Function.identity(), (a, b) -> a));
        return dtoMapper.toCartResponse(cart, byId);
    }
}
