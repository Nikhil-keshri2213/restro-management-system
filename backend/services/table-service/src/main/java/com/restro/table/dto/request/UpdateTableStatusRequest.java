package com.restro.table.dto.request;

import com.restro.table.enums.TableStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateTableStatusRequest(
        @NotNull(message = "Table status is required")
        TableStatus status
) {}