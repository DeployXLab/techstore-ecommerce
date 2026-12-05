package com.techstore.api.service;

import com.techstore.api.dto.response.*;
import com.techstore.api.entity.*;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;

@Component
public class DtoMapper {

    public UserResponse toUserResponse(User user) {
        String role = user.getRoles().stream()
                .anyMatch(r -> r.getName() == RoleName.ROLE_ADMIN)
                ? "ADMIN"
                : "CUSTOMER";
        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                role,
                user.getCreatedAt()
        );
    }

    public AddressResponse toAddressResponse(Address address) {
        return new AddressResponse(
                address.getId(),
                address.getLabel(),
                address.getRecipientName(),
                address.getPhone(),
                address.getStreetAddress(),
                address.getCity(),
                address.getPostalCode(),
                address.isDefaultAddress(),
                address.getCreatedAt()
        );
    }

    public CategoryResponse toCategoryResponse(Category category, long productCount) {
        return new CategoryResponse(
                category.getId(),
                category.getName(),
                category.getSlug(),
                category.getDescription(),
                category.getImageUrl(),
                category.getIconName(),
                category.isActive(),
                productCount
        );
    }

    public ProductResponse toProductResponse(Product product) {
        List<String> gallery = product.getImages().stream()
                .map(ProductImage::getImageUrl)
                .toList();
        String primaryImage = product.getImages().stream()
                .filter(ProductImage::isPrimaryImage)
                .map(ProductImage::getImageUrl)
                .findFirst()
                .orElse(gallery.isEmpty() ? "" : gallery.get(0));

        return new ProductResponse(
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getSlug(),
                product.getBrand(),
                product.getCategory().getId(),
                product.getCategory().getSlug(),
                product.getCategory().getName(),
                product.getShortDescription(),
                product.getDescription(),
                product.getPrice(),
                product.getDiscountPrice(),
                product.getStockQuantity(),
                product.getLowStockThreshold(),
                product.getWarrantyMonths(),
                primaryImage,
                gallery,
                new LinkedHashMap<>(product.getSpecifications()),
                product.isTrending(),
                product.isNewArrival(),
                product.isSpecialOffer(),
                product.isActive(),
                product.getRating(),
                product.getReviewCount(),
                product.getCreatedAt()
        );
    }

    public CartResponse toCartResponse(Cart cart) {
        List<CartItemResponse> itemResponses = cart.getItems().stream()
                .map(item -> {
                    BigDecimal unitPrice = item.getProduct().getEffectivePrice();
                    BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(item.getQuantity()));
                    return new CartItemResponse(
                            item.getId(),
                            toProductResponse(item.getProduct()),
                            item.getQuantity(),
                            lineTotal
                    );
                })
                .toList();

        int totalItems = cart.getItems().stream().mapToInt(CartItem::getQuantity).sum();
        BigDecimal subtotal = itemResponses.stream()
                .map(CartItemResponse::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new CartResponse(
                cart.getId(),
                itemResponses,
                totalItems,
                subtotal,
                cart.getUpdatedAt()
        );
    }

    public OrderResponse toOrderResponse(Order order) {
        List<OrderItemResponse> itemResponses = order.getItems().stream()
                .map(item -> new OrderItemResponse(
                        item.getProduct() != null ? item.getProduct().getId() : null,
                        item.getProductSlug(),
                        item.getProductName(),
                        item.getProductSku(),
                        item.getImageUrl(),
                        item.getUnitPrice(),
                        item.getQuantity(),
                        item.getLineTotal()
                ))
                .toList();

        return new OrderResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getUser().getId(),
                order.getUser().getFullName(),
                order.getUser().getEmail(),
                order.getStatus(),
                order.getPaymentMethod(),
                order.getPaymentStatus(),
                order.getDeliveryType(),
                order.getSubtotal(),
                order.getShippingFee(),
                order.getTotalAmount(),
                order.getShippingName(),
                order.getShippingPhone(),
                order.getShippingAddress(),
                order.getShippingCity(),
                order.getShippingPostalCode(),
                order.getNotes(),
                itemResponses,
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
    }
}
