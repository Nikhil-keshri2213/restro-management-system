package com.restro.billing.client.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record OrderServiceOrderItemResponse(
        UUID id,
        String menuItemId,
        String itemName,
        Integer quantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal,
        Instant createdAt,
        Instant updatedAt
) {
}
