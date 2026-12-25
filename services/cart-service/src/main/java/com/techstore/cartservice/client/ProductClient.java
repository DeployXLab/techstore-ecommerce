package com.techstore.cartservice.client;

import com.techstore.cartservice.dto.response.ProductResponse;

import java.util.Collection;
import java.util.List;

/**
 * Reads live product data from product-service. Behind an interface so
 * cart logic can be unit-tested with a mock (no HTTP, no product-service).
 * Implementations throw ProductServiceUnavailableException on any
 * downstream failure; missing product ids are simply absent from the result.
 */
public interface ProductClient {
    List<ProductResponse> getProducts(Collection<Long> productIds);
}
