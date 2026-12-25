package com.techstore.orderservice.dto.response;

import java.time.Instant;

public record HealthResponse(
    String status,
    String service,
    String database,
    Instant timestamp
) {}
