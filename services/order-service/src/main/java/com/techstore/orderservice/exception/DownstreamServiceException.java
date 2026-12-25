package com.techstore.orderservice.exception;

import org.springframework.http.HttpStatus;

/**
 * A call to product-service or cart-service failed. Business errors
 * from downstream (400/404/409, e.g. insufficient stock) keep their
 * status and message; unreachable or 5xx downstream services become
 * 502 Bad Gateway. The response body is always the plain ApiError
 * shape — never a stack trace.
 */
public class DownstreamServiceException extends RuntimeException {

    private final HttpStatus status;

    public DownstreamServiceException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public DownstreamServiceException(HttpStatus status, String message, Throwable cause) {
        super(message, cause);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
