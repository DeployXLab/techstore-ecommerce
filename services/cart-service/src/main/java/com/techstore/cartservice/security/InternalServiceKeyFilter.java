package com.techstore.cartservice.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.techstore.cartservice.exception.ApiError;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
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
 * Guards /internal/** with the shared X-Internal-Service-Key header.
 * Internal endpoints are service-to-service only (never via the frontend);
 * a missing/wrong key gets a 401 ApiError, same shape as other errors.
 */
@Component
public class InternalServiceKeyFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-Internal-Service-Key";

    private final String expectedKey;
    private final ObjectMapper objectMapper;

    public InternalServiceKeyFilter(
            @Value("${app.internal.service-key}") String expectedKey,
            ObjectMapper objectMapper) {
        if (expectedKey.isBlank()) {
            throw new IllegalArgumentException("INTERNAL_SERVICE_KEY must not be blank");
        }
        this.expectedKey = expectedKey;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(@NonNull HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/internal/");
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain)
            throws ServletException, IOException {
        String provided = request.getHeader(HEADER);
        boolean ok = provided != null && MessageDigest.isEqual(
                provided.getBytes(StandardCharsets.UTF_8),
                expectedKey.getBytes(StandardCharsets.UTF_8));
        if (!ok) {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            objectMapper.writeValue(response.getOutputStream(), new ApiError(
                    Instant.now(), HttpStatus.UNAUTHORIZED.value(), "Unauthorized",
                    "Invalid or missing internal service key.",
                    request.getRequestURI(), null));
            return;
        }
        filterChain.doFilter(request, response);
    }
}
