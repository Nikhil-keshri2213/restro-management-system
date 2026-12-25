package com.restro.events.order;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderCreatedEvent(
        UUID eventId,
        UUID orderId,
        UUID restaurantId,
        UUID sessionId,
        UUID tableId,
        List<OrderItem> items,
        BigDecimal subtotal,
        Instant createdAt
) {

    public record OrderItem(
            String menuItemId,
            String itemName,
            Integer quantity,
            BigDecimal unitPrice,
            BigDecimal lineTotal
    ) {}
}