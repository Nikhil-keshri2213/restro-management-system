package com.restro.billing.client.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderServiceOrderResponse(
        UUID id,
        UUID restaurantId,
        UUID sessionId,
        UUID tableId,
        String status,
        List<OrderServiceOrderItemResponse> items,
        BigDecimal subtotal,
        Instant createdAt,
        Instant updatedAt
) {
}
