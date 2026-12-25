package com.restro.kitchen.dto.response;

import java.math.BigDecimal;

public record KitchenTicketItemResponse(
        String menuItemId,
        String itemName,
        Integer quantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal
) {}