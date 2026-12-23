package com.restro.order.dto.response;

import com.restro.order.enums.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderResponse(

        UUID id,
        UUID restaurantId,
        UUID sessionId,
        UUID tableId,
        OrderStatus status,
        List<OrderItemResponse> items,
        BigDecimal subtotal,
        Instant createdAt,
        Instant updatedAt

) {}
