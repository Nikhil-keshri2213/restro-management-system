package com.restro.billing.dto.response;

import java.math.BigDecimal;
import java.util.UUID;

public record BillItemResponse(
        UUID id,
        UUID orderId,
        String menuItemId,
        String itemName,
        Integer quantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal
) {}
