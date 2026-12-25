package com.techstore.orderservice.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** One {productId, quantity} line sent to / received from internal APIs. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record InternalItem(Long productId, Integer quantity) {}
