package com.techstore.productservice.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.techstore.productservice.exception.ApiError;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;

/**
 * Guards the service-to-service API under /internal/**. Callers
 * (cart-service, order-service) must send the shared secret in the
 * X-Internal-Service-Key header; it must match INTERNAL_SERVICE_KEY.
 * These endpoints are never called by the browser/frontend and
 * must not be exposed publicly through Nginx/API gateway routing.
 *
 * A missing or wrong key gets the same ApiError shape as the rest
 * of the API, with status 401.
 */
@Component
@RequiredArgsConstructor
public class InternalServiceKeyFilter extends OncePerRequestFilter {

    public static final String HEADER_NAME = "X-Internal-Service-Key";

    private final ObjectMapper objectMapper;

    @Value("${app.internal.service-key:local-dev-only-change-me}")
    private String internalServiceKey;

    @Override
    protected boolean shouldNotFilter(@NonNull HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/internal/");
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        String provided = request.getHeader(HEADER_NAME);
        if (provided == null || !constantTimeEquals(provided, internalServiceKey)) {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            ApiError err = new ApiError(
                    Instant.now(),
                    HttpStatus.UNAUTHORIZED.value(),
                    "Unauthorized",
                    "A valid internal service key is required to access this resource.",
                    request.getRequestURI(),
                    null
            );
            objectMapper.writeValue(response.getOutputStream(), err);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private boolean constantTimeEquals(String a, String b) {
        return MessageDigest.isEqual(
                a.getBytes(StandardCharsets.UTF_8),
                b.getBytes(StandardCharsets.UTF_8)
        );
    }
}
