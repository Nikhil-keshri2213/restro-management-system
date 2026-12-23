package com.restro.order.dto.client;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record MenuItemClientResponse(
        String id,
        UUID restaurantId,
        String name,
        String description,
        String category,
        BigDecimal price,
        String imageUrl,
        Boolean vegetarian,
        Boolean available,
        Instant createdAt,
        Instant updatedAt
) {
}
