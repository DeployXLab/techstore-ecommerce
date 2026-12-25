package com.techstore.orderservice.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.techstore.orderservice.dto.response.ProductResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;
import java.util.List;

/**
 * RestClient implementation of the internal product-service API.
 * Base URL from PRODUCT_SERVICE_URL (default
 * http://product-service:8082); every call sends
 * X-Internal-Service-Key.
 */
@Component
public class RestProductClient implements ProductClient {

    static final String INTERNAL_KEY_HEADER = "X-Internal-Service-Key";
    private static final String SERVICE_NAME = "Product service";

    private final RestClient restClient;
    private final String internalServiceKey;

    public RestProductClient(
            @Value("${app.services.product-url:http://product-service:8082}") String productServiceUrl,
            @Value("${app.services.internal-service-key:local-dev-only-change-me}") String internalServiceKey
    ) {
        this.internalServiceKey = internalServiceKey;
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(15));
        this.restClient = RestClient.builder()
                .baseUrl(productServiceUrl)
                .requestFactory(requestFactory)
                .build();
    }

    @Override
    public List<ReservedItem> reserve(List<InternalItem> items) {
        try {
            ReserveResponse response = restClient.post()
                    .uri("/internal/v1/products/reserve")
                    .header(INTERNAL_KEY_HEADER, internalServiceKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new ItemsRequest(items))
                    .retrieve()
                    .body(ReserveResponse.class);
            if (response == null || response.items() == null || response.items().isEmpty()) {
                throw DownstreamErrorMapper.badResponse(SERVICE_NAME);
            }
            return response.items();
        } catch (RestClientResponseException ex) {
            throw DownstreamErrorMapper.fromResponse(SERVICE_NAME, ex);
        } catch (ResourceAccessException ex) {
            throw DownstreamErrorMapper.fromAccess(SERVICE_NAME, ex);
        }
    }

    @Override
    public void restore(List<InternalItem> items) {
        if (items == null || items.isEmpty()) {
            return;
        }
        try {
            restClient.post()
                    .uri("/internal/v1/products/restore")
                    .header(INTERNAL_KEY_HEADER, internalServiceKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new ItemsRequest(items))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException ex) {
            throw DownstreamErrorMapper.fromResponse(SERVICE_NAME, ex);
        } catch (ResourceAccessException ex) {
            throw DownstreamErrorMapper.fromAccess(SERVICE_NAME, ex);
        }
    }

    @Override
    public ProductStats getStats() {
        try {
            StatsResponse response = restClient.get()
                    .uri("/internal/v1/products/stats")
                    .header(INTERNAL_KEY_HEADER, internalServiceKey)
                    .retrieve()
                    .body(StatsResponse.class);
            if (response == null) {
                throw DownstreamErrorMapper.badResponse(SERVICE_NAME);
            }
            return new ProductStats(
                    response.totalProducts(),
                    response.lowStockCount(),
                    response.outOfStockCount(),
                    response.lowStockProducts() == null ? List.of() : response.lowStockProducts()
            );
        } catch (RestClientResponseException ex) {
            throw DownstreamErrorMapper.fromResponse(SERVICE_NAME, ex);
        } catch (ResourceAccessException ex) {
            throw DownstreamErrorMapper.fromAccess(SERVICE_NAME, ex);
        }
    }

    public record ItemsRequest(List<InternalItem> items) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ReserveResponse(List<ReservedItem> items) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record StatsResponse(
            long totalProducts,
            long lowStockCount,
            long outOfStockCount,
            List<ProductResponse> lowStockProducts
    ) {}
}
