package com.restro.billing.dto.response;

import com.restro.billing.enums.PaymentMethod;
import com.restro.billing.enums.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentResponse(

        UUID id,
        UUID billId,
        BigDecimal amount,
        PaymentMethod paymentMethod,
        PaymentStatus paymentStatus,
        String transactionReference,
        Instant paidAt,
        Instant createdAt

) {}
