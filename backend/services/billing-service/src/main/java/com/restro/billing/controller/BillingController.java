package com.restro.billing.controller;

import com.restro.billing.dto.request.GenerateBillRequest;
import com.restro.billing.dto.request.RecordPaymentRequest;
import com.restro.billing.dto.response.BillResponse;
import com.restro.billing.dto.response.PaymentResponse;
import com.restro.billing.service.BillingService;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/billing")
public class BillingController {

    private final BillingService billingService;

    public BillingController(BillingService billingService) {
        this.billingService = billingService;
    }

    // Generate consolidated bill for a dining session
    @PostMapping("/generate")
    public ResponseEntity<BillResponse> generateBill(
            @Valid @RequestBody GenerateBillRequest request
    ) {
        BillResponse response = billingService.generateBill(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // Get bill by ID
    @GetMapping("/{billId}")
    public ResponseEntity<BillResponse> getBillById(
            @PathVariable UUID billId
    ) {
        return ResponseEntity.ok(
                billingService.getBillById(billId)
        );
    }

    // Get bill by dining session ID
    @GetMapping("/session/{sessionId}")
    public ResponseEntity<BillResponse> getBillBySessionId(
            @PathVariable UUID sessionId
    ) {
        return ResponseEntity.ok(
                billingService.getBillBySessionId(sessionId)
        );
    }

    // Record payment
    @PostMapping("/{billId}/payments")
    public ResponseEntity<PaymentResponse> recordPayment(
            @PathVariable UUID billId,
            @Valid @RequestBody RecordPaymentRequest request
    ) {
        PaymentResponse response =
                billingService.recordPayment(billId, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // Get payment history
    @GetMapping("/{billId}/payments")
    public ResponseEntity<List<PaymentResponse>> getPaymentsByBillId(
            @PathVariable UUID billId
    ) {
        return ResponseEntity.ok(
                billingService.getPaymentsByBillId(billId)
        );
    }
}
