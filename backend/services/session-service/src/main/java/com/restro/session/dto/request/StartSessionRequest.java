package com.restro.session.dto.request;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record StartSessionRequest(
  @NotNull(message = "Table ID is required") UUID tableId
) {}