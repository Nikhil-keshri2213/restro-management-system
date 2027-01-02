package com.restro.billing.client.dto;

import java.time.Instant;
import java.util.UUID;

public record SessionServiceSessionResponse(
        UUID id,
        UUID tableId,
        String customerName,
        String customerEmail,
        Integer numberOfPeople,
        String status,
        Instant startedAt,
        Instant lastActivityAt,
        boolean orderPlaced,
        Instant closedAt
) {
}