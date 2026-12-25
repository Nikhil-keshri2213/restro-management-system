package com.restro.kitchen.dto.response;

import com.restro.kitchen.enums.KitchenOrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record KitchenTicketResponse(
        String id,
        UUID orderId,
        UUID restaurantId,
        UUID sessionId,
        UUID tableId,
        List<KitchenTicketItemResponse> items,
        BigDecimal subtotal,
        KitchenOrderStatus status,
        Instant createdAt,
        Instant updatedAt
) {}