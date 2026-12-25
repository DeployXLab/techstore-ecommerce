package com.techstore.orderservice.client;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;
import java.util.List;

/**
 * RestClient implementation of the internal cart-service API.
 * Base URL from CART_SERVICE_URL (default http://cart-service:8083);
 * every call sends X-Internal-Service-Key.
 *
 * The cart-items response is read flexibly: either
 * {"items":[{productId,quantity}, ...]} or a bare JSON array of the
 * same objects, so the exact wrapper cart-service chooses does not
 * break checkout.
 */
@Component
public class RestCartClient implements CartClient {

    private static final String SERVICE_NAME = "Cart service";

    private final RestClient restClient;
    private final String internalServiceKey;
    private final ObjectMapper objectMapper;

    public RestCartClient(
            @Value("${app.services.cart-url:http://cart-service:8083}") String cartServiceUrl,
            @Value("${app.services.internal-service-key:local-dev-only-change-me}") String internalServiceKey,
            ObjectMapper objectMapper
    ) {
        this.internalServiceKey = internalServiceKey;
        this.objectMapper = objectMapper;
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(15));
        this.restClient = RestClient.builder()
                .baseUrl(cartServiceUrl)
                .requestFactory(requestFactory)
                .build();
    }

    @Override
    public List<InternalItem> getItems(Long userId) {
        try {
            String body = restClient.get()
                    .uri("/internal/v1/carts/{userId}/items", userId)
                    .header(RestProductClient.INTERNAL_KEY_HEADER, internalServiceKey)
                    .retrieve()
                    .body(String.class);
            return parseItems(body);
        } catch (RestClientResponseException ex) {
            // A missing cart is just an empty cart, as in the monolith.
            if (ex.getStatusCode().value() == 404) {
                return List.of();
            }
            throw DownstreamErrorMapper.fromResponse(SERVICE_NAME, ex);
        } catch (ResourceAccessException ex) {
            throw DownstreamErrorMapper.fromAccess(SERVICE_NAME, ex);
        }
    }

    @Override
    public void clearItems(Long userId) {
        try {
            restClient.delete()
                    .uri("/internal/v1/carts/{userId}/items", userId)
                    .header(RestProductClient.INTERNAL_KEY_HEADER, internalServiceKey)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException ex) {
            throw DownstreamErrorMapper.fromResponse(SERVICE_NAME, ex);
        } catch (ResourceAccessException ex) {
            throw DownstreamErrorMapper.fromAccess(SERVICE_NAME, ex);
        }
    }

    private List<InternalItem> parseItems(String body) {
        if (body == null || body.isBlank()) {
            return List.of();
        }
        try {
            JsonNode root = objectMapper.readTree(body);
            JsonNode itemsNode = root.isArray() ? root : root.get("items");
            if (itemsNode == null || itemsNode.isNull()) {
                return List.of();
            }
            List<InternalItem> items = objectMapper.convertValue(
                    itemsNode, new TypeReference<List<InternalItem>>() {});
            return items == null ? List.of() : items;
        } catch (Exception ex) {
            throw DownstreamErrorMapper.badResponse(SERVICE_NAME);
        }
    }
}
