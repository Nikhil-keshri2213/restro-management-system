package com.restro.billing.repository;

import com.restro.billing.entities.BillItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface BillItemRepository extends JpaRepository<BillItem, UUID> {
    List<BillItem> findByBillId(UUID billId);
    List<BillItem> findByOrderId(UUID orderId);
    void deleteByBillId(UUID billId);
}
