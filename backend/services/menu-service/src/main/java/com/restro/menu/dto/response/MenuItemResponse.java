package com.restro.menu.dto.response;

import com.restro.menu.enums.MenuCategory;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record MenuItemResponse(
        String id,
        UUID restaurantId,
        String name,
        String description,
        MenuCategory category,
        BigDecimal price,
        String imageUrl,
        Boolean vegetarian,
        Boolean available,
        Instant createdAt,
        Instant updatedAt
) {}
