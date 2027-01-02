
package com.restro.billing.dto.response;

import com.restro.billing.enums.BillStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record BillResponse(

        UUID id,
        String billNumber,
        UUID restaurantId,
        UUID sessionId,

        String customerName,
        String customerEmail,

        BigDecimal subtotal,
        BigDecimal taxAmount,
        BigDecimal discountAmount,
        BigDecimal grandTotal,

        BillStatus status,

        List<BillItemResponse> items,
        List<PaymentResponse> payments,

        Instant createdAt,
        Instant updatedAt

) {
}
