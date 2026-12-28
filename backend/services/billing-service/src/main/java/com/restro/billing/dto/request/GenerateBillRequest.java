package com.restro.billing.dto.request;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record GenerateBillRequest(

        @NotNull(message = "Restaurant ID is required")
        UUID restaurantId,

        @NotNull(message = "Session ID is required")
        UUID sessionId

) {}
