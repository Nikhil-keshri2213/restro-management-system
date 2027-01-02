
package com.restro.session.client.dto;

import java.util.UUID;

public record TableServiceResponse(
        UUID id,
        UUID restaurantId,
        String tableNumber,
        Short capacity,
        String status
) {}
