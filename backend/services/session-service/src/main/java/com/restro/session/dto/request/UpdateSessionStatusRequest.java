package com.restro.session.dto.request;

import com.restro.session.enums.SessionStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateSessionStatusRequest(
        @NotNull(message = "Session status is required")
        SessionStatus status
) {
}