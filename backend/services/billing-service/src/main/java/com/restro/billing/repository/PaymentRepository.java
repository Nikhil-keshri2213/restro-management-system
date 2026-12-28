package com.restro.billing.repository;

import com.restro.billing.entities.Payment;
import com.restro.billing.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    List<Payment> findByBillIdOrderByCreatedAtDesc(UUID billId);
    List<Payment> findByBillIdAndPaymentStatus(UUID billId, PaymentStatus paymentStatus);
    boolean existsByTransactionReference(String transactionReference);
}
