package com.techstore.productservice.controller;

import com.techstore.productservice.dto.internal.ProductBatchRequest;
import com.techstore.productservice.dto.internal.ProductStatsResponse;
import com.techstore.productservice.dto.internal.ReserveStockResponse;
import com.techstore.productservice.dto.internal.StockItemsRequest;
import com.techstore.productservice.dto.response.ProductResponse;
import com.techstore.productservice.service.InternalProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Service-to-service API for cart-service and order-service.
 * Every request must carry the X-Internal-Service-Key header
 * (enforced by InternalServiceKeyFilter). Do not route /internal/**
 * from the public frontend/Nginx.
 */
@RestController
@RequestMapping("/internal/v1/products")
@RequiredArgsConstructor
public class InternalProductController {

    private final InternalProductService internalProductService;

    @PostMapping("/batch")
    public ResponseEntity<List<ProductResponse>> getProductsBatch(
            @Valid @RequestBody ProductBatchRequest request
    ) {
        return ResponseEntity.ok(internalProductService.getProductsBatch(request));
    }

    @PostMapping("/reserve")
    public ResponseEntity<ReserveStockResponse> reserveStock(
            @Valid @RequestBody StockItemsRequest request
    ) {
        return ResponseEntity.ok(internalProductService.reserveStock(request));
    }

    @PostMapping("/restore")
    public ResponseEntity<Void> restoreStock(
            @Valid @RequestBody StockItemsRequest request
    ) {
        internalProductService.restoreStock(request);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/stats")
    public ResponseEntity<ProductStatsResponse> getStats() {
        return ResponseEntity.ok(internalProductService.getStats());
    }
}
