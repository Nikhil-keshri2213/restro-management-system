package com.restro.order.dto.client;

import java.time.Instant;
import java.util.UUID;

public record SessionClientResponse(
        UUID id,
        UUID tableId,
        String status,
        Instant startedAt,
        Instant lastActivityAt,
        Boolean orderPlaced,
        Instant closedAt
) {
}
