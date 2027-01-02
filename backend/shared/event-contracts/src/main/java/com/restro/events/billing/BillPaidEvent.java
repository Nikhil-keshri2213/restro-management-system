package com.restro.events.billing;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record BillPaidEvent(

        UUID eventId,

        UUID billId,
        String billNumber,

        UUID sessionId,
        UUID restaurantId,

        String customerName,
        String customerEmail,

        BigDecimal subtotal,
        BigDecimal taxAmount,
        BigDecimal discountAmount,
        BigDecimal grandTotal,

        List<BillPaidItem> items,

        UUID paymentId,
        BigDecimal paymentAmount,
        String paymentMethod,
        String paymentStatus,

        Instant paidAt

) {
}
