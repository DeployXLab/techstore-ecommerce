package com.techstore.productservice.controller;

import com.techstore.productservice.dto.response.ProductResponse;
import com.techstore.productservice.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @GetMapping
    public ResponseEntity<List<ProductResponse>> getProducts(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) Boolean inStockOnly,
            @RequestParam(required = false) Boolean specialOfferOnly,
            @RequestParam(required = false, defaultValue = "featured") String sort
    ) {
        return ResponseEntity.ok(
                productService.getProducts(q, category, brand, minPrice, maxPrice, inStockOnly, specialOfferOnly, sort)
        );
    }

    @GetMapping("/brands")
    public ResponseEntity<List<String>> getActiveBrands() {
        return ResponseEntity.ok(productService.getActiveBrands());
    }

    @GetMapping("/search")
    public ResponseEntity<List<ProductResponse>> searchProducts(@RequestParam String q) {
        return ResponseEntity.ok(productService.getProducts(q, null, null, null, null, null, null, "featured"));
    }

    @GetMapping("/category/{slug}")
    public ResponseEntity<List<ProductResponse>> getByCategory(@PathVariable String slug) {
        return ResponseEntity.ok(productService.getProducts(null, slug, null, null, null, null, null, "featured"));
    }

    @GetMapping("/{id:\\d+}")
    public ResponseEntity<ProductResponse> getProductById(@PathVariable Long id) {
        return ResponseEntity.ok(productService.getProductById(id));
    }

    @GetMapping("/slug/{slug}")
    public ResponseEntity<ProductResponse> getProductBySlug(@PathVariable String slug) {
        return ResponseEntity.ok(productService.getProductBySlug(slug));
    }
}
