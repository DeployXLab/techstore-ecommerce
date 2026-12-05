package com.techstore.api.dto.response;

public record CategoryResponse(
    Long id,
    String name,
    String slug,
    String description,
    String imageUrl,
    String iconName,
    boolean active,
    long productCount
) {}
