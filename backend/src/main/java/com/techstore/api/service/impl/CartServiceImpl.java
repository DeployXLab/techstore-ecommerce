package com.techstore.api.service.impl;

import com.techstore.api.dto.request.CartItemRequest;
import com.techstore.api.dto.request.UpdateCartItemRequest;
import com.techstore.api.dto.response.CartResponse;
import com.techstore.api.entity.Cart;
import com.techstore.api.entity.CartItem;
import com.techstore.api.entity.Product;
import com.techstore.api.entity.User;
import com.techstore.api.exception.InsufficientStockException;
import com.techstore.api.exception.ResourceNotFoundException;
import com.techstore.api.repository.CartRepository;
import com.techstore.api.repository.ProductRepository;
import com.techstore.api.repository.UserRepository;
import com.techstore.api.service.CartService;
import com.techstore.api.service.DtoMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CartServiceImpl implements CartService {

    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final DtoMapper dtoMapper;

    @Override
    @Transactional
    public CartResponse getCart(Long userId) {
        Cart cart = getOrCreateCart(userId);
        return dtoMapper.toCartResponse(cart);
    }

    @Override
    @Transactional
    public CartResponse addItem(Long userId, CartItemRequest request) {
        Cart cart = getOrCreateCart(userId);
        Product product = productRepository.findByIdAndActiveTrue(request.productId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found."));

        Optional<CartItem> existingOpt = cart.getItems().stream()
                .filter(i -> i.getProduct().getId().equals(product.getId()))
                .findFirst();

        int desiredQty = existingOpt.map(i -> i.getQuantity() + request.quantity())
                .orElse(request.quantity());

        if (product.getStockQuantity() < desiredQty) {
            throw new InsufficientStockException(
                    "Only " + product.getStockQuantity() + " unit(s) available for '" + product.getName() + "'."
            );
        }

        if (existingOpt.isPresent()) {
            existingOpt.get().setQuantity(desiredQty);
        } else {
            cart.getItems().add(CartItem.builder()
                    .cart(cart)
                    .product(product)
                    .quantity(desiredQty)
                    .build());
        }

        return dtoMapper.toCartResponse(cartRepository.save(cart));
    }

    @Override
    @Transactional
    public CartResponse updateItemQuantity(Long userId, Long productId, UpdateCartItemRequest request) {
        Cart cart = getOrCreateCart(userId);
        CartItem item = cart.getItems().stream()
                .filter(i -> i.getProduct().getId().equals(productId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Item not found in cart."));

        if (request.quantity() == 0) {
            cart.getItems().remove(item);
            return dtoMapper.toCartResponse(cartRepository.save(cart));
        }

        Product product = item.getProduct();
        if (product.getStockQuantity() < request.quantity()) {
            throw new InsufficientStockException(
                    "Only " + product.getStockQuantity() + " unit(s) available for '" + product.getName() + "'."
            );
        }

        item.setQuantity(request.quantity());
        return dtoMapper.toCartResponse(cartRepository.save(cart));
    }

    @Override
    @Transactional
    public CartResponse removeItem(Long userId, Long productId) {
        Cart cart = getOrCreateCart(userId);
        boolean removed = cart.getItems().removeIf(i -> i.getProduct().getId().equals(productId));
        if (!removed) {
            throw new ResourceNotFoundException("Item not found in cart.");
        }
        return dtoMapper.toCartResponse(cartRepository.save(cart));
    }

    @Override
    @Transactional
    public void clearCart(Long userId) {
        cartRepository.findByUserId(userId).ifPresent(cart -> {
            cart.getItems().clear();
            cartRepository.save(cart);
        });
    }

    private Cart getOrCreateCart(Long userId) {
        return cartRepository.findByUserId(userId).orElseGet(() -> {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("User not found."));
            return cartRepository.save(Cart.builder().user(user).build());
        });
    }
}
