package com.techstore.orderservice.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.techstore.orderservice.exception.DownstreamServiceException;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Maps product/cart-service failures to DownstreamServiceException:
 * downstream business errors (400/404/409) keep their status and
 * message so e.g. "Insufficient stock..." still reaches the customer;
 * anything else (5xx, timeout, connection refused) becomes a plain
 * 502. Downstream bodies are never forwarded wholesale and no stack
 * trace is exposed.
 */
final class DownstreamErrorMapper {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private DownstreamErrorMapper() {}

    static DownstreamServiceException fromResponse(String serviceName, RestClientResponseException ex) {
        HttpStatus downstreamStatus = HttpStatus.resolve(ex.getStatusCode().value());
        String downstreamMessage = extractMessage(ex.getResponseBodyAsString());
        if (downstreamStatus == HttpStatus.BAD_REQUEST
                || downstreamStatus == HttpStatus.NOT_FOUND
                || downstreamStatus == HttpStatus.CONFLICT) {
            return new DownstreamServiceException(
                    downstreamStatus,
                    downstreamMessage != null ? downstreamMessage : defaultMessage(serviceName),
                    ex
            );
        }
        return new DownstreamServiceException(HttpStatus.BAD_GATEWAY, defaultMessage(serviceName), ex);
    }

    static DownstreamServiceException fromAccess(String serviceName, ResourceAccessException ex) {
        return new DownstreamServiceException(HttpStatus.BAD_GATEWAY, defaultMessage(serviceName), ex);
    }

    static DownstreamServiceException badResponse(String serviceName) {
        return new DownstreamServiceException(HttpStatus.BAD_GATEWAY, defaultMessage(serviceName));
    }

    private static String defaultMessage(String serviceName) {
        return serviceName + " is unavailable. Please try again later.";
    }

    private static String extractMessage(String body) {
        if (body == null || body.isBlank()) {
            return null;
        }
        try {
            JsonNode node = OBJECT_MAPPER.readTree(body);
            JsonNode message = node.get("message");
            if (message != null && message.isTextual() && !message.asText().isBlank()) {
                return message.asText();
            }
        } catch (Exception ignored) {
            // Non-JSON downstream body: fall back to the default message.
        }
        return null;
    }
}
