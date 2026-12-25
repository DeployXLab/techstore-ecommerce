package com.techstore.productservice.service;

import com.techstore.productservice.dto.request.InventoryUpdateRequest;
import com.techstore.productservice.dto.request.ProductRequest;
import com.techstore.productservice.dto.response.ProductResponse;

import java.math.BigDecimal;
import java.util.List;

public interface ProductService {
    List<ProductResponse> getProducts(
            String search,
            String categorySlug,
            String brand,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Boolean inStockOnly,
            Boolean specialOfferOnly,
            String sort
    );

    ProductResponse getProductById(Long id);
    ProductResponse getProductBySlug(String slug);
    List<String> getActiveBrands();
    List<ProductResponse> getAllAdminProducts();
    ProductResponse createProduct(ProductRequest request);
    ProductResponse updateProduct(Long id, ProductRequest request);
    ProductResponse updateInventory(Long id, InventoryUpdateRequest request);
    void deleteProduct(Long id);
}
