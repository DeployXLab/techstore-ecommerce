package com.techstore.cartservice.client;

import com.techstore.cartservice.dto.response.ProductResponse;
import com.techstore.cartservice.exception.ProductServiceUnavailableException;
import com.techstore.cartservice.security.InternalServiceKeyFilter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

@Slf4j
@Component
public class RestClientProductClient implements ProductClient {

    private final RestClient restClient;
    private final String internalServiceKey;

    public RestClientProductClient(
            @Value("${app.product-service.url}") String productServiceUrl,
            @Value("${app.internal.service-key}") String internalServiceKey) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(15));
        this.restClient = RestClient.builder()
                .baseUrl(productServiceUrl)
                .requestFactory(factory)
                .build();
        this.internalServiceKey = internalServiceKey;
    }

    private record ProductBatchRequest(List<Long> productIds) {}

    @Override
    public List<ProductResponse> getProducts(Collection<Long> productIds) {
        if (productIds == null || productIds.isEmpty()) {
            return List.of();
        }
        try {
            ProductResponse[] body = restClient.post()
                    .uri("/internal/v1/products/batch")
                    .header(InternalServiceKeyFilter.HEADER, internalServiceKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new ProductBatchRequest(List.copyOf(productIds)))
                    .retrieve()
                    .body(ProductResponse[].class);
            if (body == null) {
                throw new ProductServiceUnavailableException(
                        "Product service is unavailable. Please try again later.");
            }
            return Arrays.asList(body);
        } catch (RestClientException | IllegalArgumentException ex) {
            // Connection refused, timeout, or non-2xx from product-service:
            // surface one clear 503, never a stack trace to the client.
            log.warn("Product-service batch call failed", ex);
            throw new ProductServiceUnavailableException(
                    "Product service is unavailable. Please try again later.");
        }
    }
}
