package com.restro.table.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

public record CreateTableRequest(
    
        @NotNull(message = "Restaurant ID is required")
        UUID restaurantId,

        @NotBlank(message = "Table number is required")
        String tableNumber,

        @NotNull(message = "Table capacity is required")
        @Positive(message = "Table capacity must be greater than zero")
        Short capacity
) {}