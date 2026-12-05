package com.techstore.api.service.impl;

import com.techstore.api.dto.request.InventoryUpdateRequest;
import com.techstore.api.dto.request.ProductRequest;
import com.techstore.api.dto.response.ProductResponse;
import com.techstore.api.entity.Category;
import com.techstore.api.entity.Product;
import com.techstore.api.exception.BadRequestException;
import com.techstore.api.repository.CategoryRepository;
import com.techstore.api.repository.ProductRepository;
import com.techstore.api.service.DtoMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceImplTest {

    @Mock private ProductRepository productRepository;
    @Mock private CategoryRepository categoryRepository;

    private ProductServiceImpl productService;

    @BeforeEach
    void setUp() {
        productService = new ProductServiceImpl(productRepository, categoryRepository, new DtoMapper());
    }

    @Test
    void createProduct_throwsBadRequestWhenDiscountExceedsPrice() {
        ProductRequest req = new ProductRequest(
                "TS-100",
                "Test Laptop",
                "ASUS",
                "laptops",
                "Short",
                "Long description",
                BigDecimal.valueOf(200000),
                BigDecimal.valueOf(250000),
                10,
                5,
                12,
                "https://example.com/img.jpg",
                List.of(),
                Map.of(),
                false,
                true,
                false,
                true
        );

        when(productRepository.existsBySkuIgnoreCase("TS-100")).thenReturn(false);

        assertThrows(BadRequestException.class, () -> productService.createProduct(req));
        verify(productRepository, never()).save(any());
    }

    @Test
    void updateInventory_updatesStockQuantity() {
        Category cat = Category.builder().id(1L).name("Laptops").slug("laptops").build();
        Product existing = Product.builder()
                .id(5L)
                .sku("TS-LAP-01")
                .name("MacBook Air")
                .slug("macbook-air")
                .brand("Apple")
                .category(cat)
                .shortDescription("M3")
                .description("M3 Laptop")
                .price(BigDecimal.valueOf(350000))
                .stockQuantity(3)
                .build();

        when(productRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

        ProductResponse updated = productService.updateInventory(5L, new InventoryUpdateRequest(25));

        assertEquals(25, updated.stockQuantity());
    }
}
