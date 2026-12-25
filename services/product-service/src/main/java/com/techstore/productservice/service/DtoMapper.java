package com.techstore.productservice.service;

import com.techstore.productservice.dto.response.CategoryResponse;
import com.techstore.productservice.dto.response.ProductResponse;
import com.techstore.productservice.entity.Category;
import com.techstore.productservice.entity.Product;
import com.techstore.productservice.entity.ProductImage;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;

/**
 * Entity -> DTO mapping, copied from the monolith's DtoMapper
 * (category/product methods only; user/cart/order mapping belongs
 * to the other services).
 */
@Component
public class DtoMapper {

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
}
