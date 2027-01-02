package com.restro.session.dto.response;

import com.restro.session.enums.SessionStatus;
import java.time.Instant;
import java.util.UUID;

public record DiningSessionResponse(
        UUID id,
        UUID tableId,
        String customerName,
        String customerEmail,
        Integer numberOfPeople,
        SessionStatus status,
        Instant startedAt,
        Instant lastActivityAt,
        boolean orderPlaced,
        Instant closedAt
) {
}