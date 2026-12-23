
package com.restro.order.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;
import java.util.UUID;

@Data
public class CreateOrderRequest {

    @NotNull(message = "Restaurant ID is required")
    private UUID restaurantId;

    @NotNull(message = "Session ID is required")
    private UUID sessionId;

    @NotNull(message = "Table ID is required")
    private UUID tableId;

    @NotEmpty(message = "Order must contain at least one item")
    @Size(max = 50, message = "An order cannot contain more than 50 items")
    @Valid
    private List<OrderItemRequest> items;
}
