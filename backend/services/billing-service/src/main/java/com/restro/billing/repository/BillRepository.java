package com.restro.billing.repository;

import com.restro.billing.entities.Bill;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface BillRepository extends JpaRepository<Bill, UUID> {
    Optional<Bill> findByBillNumber(String billNumber);
    Optional<Bill> findBySessionId(UUID sessionId);
    boolean existsBySessionId(UUID sessionId);
}
