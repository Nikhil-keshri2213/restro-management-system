package com.restro.table.dto.response;

import com.restro.table.enums.TableStatus;

import java.time.Instant;
import java.util.UUID;

public record TableResponse(
        UUID id,
        UUID restaurantId,
        String tableNumber,
        Short capacity,
        TableStatus status,
        Instant createdAt,
        Instant updatedAt
) {}