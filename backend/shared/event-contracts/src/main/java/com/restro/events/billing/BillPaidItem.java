
package com.restro.events.billing;

import java.math.BigDecimal;

public record BillPaidItem(
        String itemName,
        Integer quantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal
) {
}
