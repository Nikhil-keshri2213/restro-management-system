
package com.restro.billing.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.restro.events.billing.BillPaidEvent;
import com.restro.events.billing.BillPaidItem;
import com.restro.billing.client.OrderServiceClient;
import com.restro.billing.client.SessionServiceClient;
import com.restro.billing.client.dto.OrderServiceOrderItemResponse;
import com.restro.billing.client.dto.OrderServiceOrderResponse;
import com.restro.billing.client.dto.SessionServiceSessionResponse;
import com.restro.billing.config.BillingProperties;
import com.restro.billing.dto.request.GenerateBillRequest;
import com.restro.billing.dto.request.RecordPaymentRequest;
import com.restro.billing.dto.response.BillItemResponse;
import com.restro.billing.dto.response.BillResponse;
import com.restro.billing.dto.response.PaymentResponse;
import com.restro.billing.entities.Bill;
import com.restro.billing.entities.BillItem;
import com.restro.billing.entities.OutboxEvent;
import com.restro.billing.entities.Payment;
import com.restro.billing.enums.BillStatus;
import com.restro.billing.enums.PaymentStatus;
import com.restro.billing.exception.BillAlreadyExistsException;
import com.restro.billing.exception.BillNotFoundException;
import com.restro.billing.exception.InvalidBillingOperationException;
import com.restro.billing.repository.BillItemRepository;
import com.restro.billing.repository.BillRepository;
import com.restro.billing.repository.OutboxEventRepository;
import com.restro.billing.repository.PaymentRepository;

import jakarta.transaction.Transactional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class BillingService {

    private static final String BILL_PAID_TOPIC =
            "restro.billing.bill-paid";

    private static final String BILL_PAID_EVENT_TYPE =
            "BillPaidEvent";

    private final BillRepository billRepository;
    private final BillItemRepository billItemRepository;
    private final PaymentRepository paymentRepository;
    private final OutboxEventRepository outboxEventRepository;

    private final OrderServiceClient orderServiceClient;
    private final SessionServiceClient sessionServiceClient;

    private final BillNumberGenerator billNumberGenerator;
    private final BillingProperties billingProperties;
    private final ObjectMapper objectMapper;

    public BillingService(
            BillRepository billRepository,
            BillItemRepository billItemRepository,
            PaymentRepository paymentRepository,
            OutboxEventRepository outboxEventRepository,
            OrderServiceClient orderServiceClient,
            SessionServiceClient sessionServiceClient,
            BillNumberGenerator billNumberGenerator,
            BillingProperties billingProperties,
            ObjectMapper objectMapper
    ) {
        this.billRepository = billRepository;
        this.billItemRepository = billItemRepository;
        this.paymentRepository = paymentRepository;
        this.outboxEventRepository = outboxEventRepository;
        this.orderServiceClient = orderServiceClient;
        this.sessionServiceClient = sessionServiceClient;
        this.billNumberGenerator = billNumberGenerator;
        this.billingProperties = billingProperties;
        this.objectMapper = objectMapper;
    }

    // ==========================================
    // GENERATE BILL
    // ==========================================

    @Transactional
    public BillResponse generateBill(GenerateBillRequest request) {

        if (billRepository.existsBySessionId(request.sessionId())) {
            throw new BillAlreadyExistsException(request.sessionId());
        }

        SessionServiceSessionResponse session =
                sessionServiceClient.getSession(request.sessionId());

        if (session == null || !request.sessionId().equals(session.id())) {
            throw new InvalidBillingOperationException(
                    "Invalid dining session details"
            );
        }

        if (session.customerName() == null
                || session.customerName().isBlank()
                || session.customerEmail() == null
                || session.customerEmail().isBlank()) {

            throw new InvalidBillingOperationException(
                    "Customer details are missing from the dining session"
            );
        }

        List<OrderServiceOrderResponse> orders =
                orderServiceClient.getOrdersBySessionId(request.sessionId());

        List<OrderServiceOrderResponse> completedOrders = orders.stream()
                .filter(order -> order != null
                        && "COMPLETED".equalsIgnoreCase(order.status()))
                .toList();

        if (completedOrders.isEmpty()) {
            throw new InvalidBillingOperationException(
                    "No completed orders found for this dining session"
            );
        }

        List<BillItem> billItems = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;

        for (OrderServiceOrderResponse order : completedOrders) {

            if (!request.sessionId().equals(order.sessionId())) {
                throw new InvalidBillingOperationException(
                        "Order does not belong to the requested session"
                );
            }

            if (!request.restaurantId().equals(order.restaurantId())) {
                throw new InvalidBillingOperationException(
                        "Order does not belong to the requested restaurant"
                );
            }

            if (order.items() == null || order.items().isEmpty()) {
                continue;
            }

            for (OrderServiceOrderItemResponse item : order.items()) {

                if (item == null
                        || item.menuItemId() == null
                        || item.itemName() == null
                        || item.quantity() == null
                        || item.quantity() <= 0
                        || item.unitPrice() == null
                        || item.unitPrice().compareTo(BigDecimal.ZERO) < 0) {

                    throw new InvalidBillingOperationException(
                            "Order contains invalid item details"
                    );
                }

                BigDecimal lineTotal = item.unitPrice()
                        .multiply(BigDecimal.valueOf(item.quantity()))
                        .setScale(2, RoundingMode.HALF_UP);

                if (item.lineTotal() != null
                        && item.lineTotal().compareTo(lineTotal) != 0) {

                    throw new InvalidBillingOperationException(
                            "Order item line total does not match its price and quantity"
                    );
                }

                BillItem billItem = BillItem.builder()
                        .orderId(order.id())
                        .menuItemId(item.menuItemId())
                        .itemName(item.itemName())
                        .quantity(item.quantity())
                        .unitPrice(item.unitPrice())
                        .lineTotal(lineTotal)
                        .build();

                billItems.add(billItem);
                subtotal = subtotal.add(lineTotal);
            }
        }

        if (billItems.isEmpty()) {
            throw new InvalidBillingOperationException(
                    "Completed orders contain no billable items"
            );
        }

        subtotal = subtotal.setScale(2, RoundingMode.HALF_UP);

        BigDecimal taxRate = billingProperties.getTaxRate();

        if (taxRate == null
                || taxRate.compareTo(BigDecimal.ZERO) < 0
                || taxRate.compareTo(BigDecimal.valueOf(100)) > 0) {

            throw new InvalidBillingOperationException(
                    "Billing tax rate must be between 0 and 100"
            );
        }

        BigDecimal taxAmount = subtotal
                .multiply(taxRate)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

        BigDecimal discountAmount = BigDecimal.ZERO.setScale(2);

        BigDecimal grandTotal = subtotal
                .add(taxAmount)
                .subtract(discountAmount)
                .setScale(2, RoundingMode.HALF_UP);

        Bill bill = Bill.builder()
                .billNumber(billNumberGenerator.generate())
                .restaurantId(request.restaurantId())
                .sessionId(request.sessionId())
                .customerName(session.customerName())
                .customerEmail(session.customerEmail())
                .subtotal(subtotal)
                .taxAmount(taxAmount)
                .discountAmount(discountAmount)
                .grandTotal(grandTotal)
                .status(BillStatus.GENERATED)
                .build();

        try {

            Bill savedBill = billRepository.saveAndFlush(bill);

            billItems.forEach(item -> item.setBillId(savedBill.getId()));

            billItemRepository.saveAll(billItems);

            return getBillResponse(savedBill);

        } catch (DataIntegrityViolationException ex) {

            throw new BillAlreadyExistsException(request.sessionId());
        }
    }

    // ==========================================
    // RECORD PAYMENT
    // ==========================================

    @Transactional
    public PaymentResponse recordPayment(
            UUID billId,
            RecordPaymentRequest request
    ) {

        Bill bill = billRepository.findById(billId)
                .orElseThrow(() -> new BillNotFoundException(billId));

        if (bill.getStatus() == BillStatus.CANCELLED) {
            throw new InvalidBillingOperationException(
                    "Payment cannot be recorded for a cancelled bill"
            );
        }

        if (bill.getStatus() == BillStatus.PAID) {
            throw new InvalidBillingOperationException(
                    "Bill is already fully paid"
            );
        }

        if (request.amount() == null
                || request.amount().compareTo(BigDecimal.ZERO) <= 0) {

            throw new InvalidBillingOperationException(
                    "Payment amount must be greater than zero"
            );
        }

        BigDecimal alreadyPaid = getSuccessfulPaymentTotal(billId);

        BigDecimal remainingAmount = bill.getGrandTotal()
                .subtract(alreadyPaid);

        BigDecimal paymentAmount = request.amount()
                .setScale(2, RoundingMode.HALF_UP);

        if (paymentAmount.compareTo(remainingAmount) > 0) {
            throw new InvalidBillingOperationException(
                    "Payment exceeds the remaining bill amount"
            );
        }

        Instant now = Instant.now();

        Payment payment = Payment.builder()
                .billId(billId)
                .amount(paymentAmount)
                .paymentMethod(request.paymentMethod())
                .paymentStatus(PaymentStatus.SUCCESS)
                .transactionReference(request.transactionReference())
                .paidAt(now)
                .build();

        Payment savedPayment = paymentRepository.save(payment);

        BigDecimal totalPaid = alreadyPaid.add(paymentAmount);

        boolean billFullyPaid =
                totalPaid.compareTo(bill.getGrandTotal()) >= 0;

        if (billFullyPaid) {

            bill.setStatus(BillStatus.PAID);

        } else {

            bill.setStatus(BillStatus.PARTIALLY_PAID);
        }

        billRepository.save(bill);

        // Create the outbox event only when the bill is fully paid.
        if (billFullyPaid) {
            createBillPaidOutboxEvent(bill, savedPayment, now);
        }

        return mapPaymentResponse(savedPayment);
    }

    // ==========================================
    // CREATE BILL PAID OUTBOX EVENT
    // ==========================================

    
private void createBillPaidOutboxEvent(
        Bill bill,
        Payment payment,
        Instant paidAt
) {

    List<BillPaidItem> items = billItemRepository
            .findByBillId(bill.getId())
            .stream()
            .map(item -> new BillPaidItem(
                    item.getItemName(),
                    item.getQuantity(),
                    item.getUnitPrice(),
                    item.getLineTotal()
            ))
            .toList();

    BillPaidEvent event = new BillPaidEvent(
            UUID.randomUUID(),

            bill.getId(),
            bill.getBillNumber(),

            bill.getSessionId(),
            bill.getRestaurantId(),

            bill.getCustomerName(),
            bill.getCustomerEmail(),

            bill.getSubtotal(),
            bill.getTaxAmount(),
            bill.getDiscountAmount(),
            bill.getGrandTotal(),

            items,

            payment.getId(),
            payment.getAmount(),
            payment.getPaymentMethod().name(),
            payment.getPaymentStatus().name(),

            paidAt
    );

    try {

        String payload = objectMapper.writeValueAsString(event);

        OutboxEvent outboxEvent = OutboxEvent.builder()
                .aggregateType("BILL")
                .aggregateId(bill.getId())
                .eventType(BILL_PAID_EVENT_TYPE)
                .topic(BILL_PAID_TOPIC)
                .payload(payload)
                .status("PENDING")
                .attempts(0)
                .createdAt(Instant.now())
                .build();

        outboxEventRepository.save(outboxEvent);

    } catch (JsonProcessingException ex) {

        throw new IllegalStateException(
                "Failed to serialize BillPaidEvent",
                ex
        );
    }
}


    // ==========================================
    // GET BILL BY ID
    // ==========================================

    @Transactional
    public BillResponse getBillById(UUID billId) {

        Bill bill = billRepository.findById(billId)
                .orElseThrow(() -> new BillNotFoundException(billId));

        return getBillResponse(bill);
    }

    // ==========================================
    // GET BILL BY SESSION ID
    // ==========================================

    @Transactional
    public BillResponse getBillBySessionId(UUID sessionId) {

        Bill bill = billRepository.findBySessionId(sessionId)
                .orElseThrow(() -> new BillNotFoundException(
                        "Bill not found for session: " + sessionId
                ));

        return getBillResponse(bill);
    }

    // ==========================================
    // GET PAYMENT HISTORY
    // ==========================================

    @Transactional
    public List<PaymentResponse> getPaymentsByBillId(UUID billId) {

        if (!billRepository.existsById(billId)) {
            throw new BillNotFoundException(billId);
        }

        return paymentRepository
                .findByBillIdOrderByCreatedAtDesc(billId)
                .stream()
                .map(this::mapPaymentResponse)
                .toList();
    }

    // ==========================================
    // HELPER METHODS
    // ==========================================

    private BillResponse getBillResponse(Bill bill) {

        List<BillItemResponse> items = billItemRepository
                .findByBillId(bill.getId())
                .stream()
                .map(this::mapBillItemResponse)
                .toList();

        List<PaymentResponse> payments = paymentRepository
                .findByBillIdOrderByCreatedAtDesc(bill.getId())
                .stream()
                .map(this::mapPaymentResponse)
                .toList();

        return new BillResponse(
                bill.getId(),
                bill.getBillNumber(),
                bill.getRestaurantId(),
                bill.getSessionId(),
                bill.getCustomerName(),
                bill.getCustomerEmail(),
                bill.getSubtotal(),
                bill.getTaxAmount(),
                bill.getDiscountAmount(),
                bill.getGrandTotal(),
                bill.getStatus(),
                items,
                payments,
                bill.getCreatedAt(),
                bill.getUpdatedAt()
        );
    }

    private BigDecimal getSuccessfulPaymentTotal(UUID billId) {

        return paymentRepository
                .findByBillIdAndPaymentStatus(
                        billId,
                        PaymentStatus.SUCCESS
                )
                .stream()
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BillItemResponse mapBillItemResponse(BillItem item) {

        return new BillItemResponse(
                item.getId(),
                item.getOrderId(),
                item.getMenuItemId(),
                item.getItemName(),
                item.getQuantity(),
                item.getUnitPrice(),
                item.getLineTotal()
        );
    }

    private PaymentResponse mapPaymentResponse(Payment payment) {

        return new PaymentResponse(
                payment.getId(),
                payment.getBillId(),
                payment.getAmount(),
                payment.getPaymentMethod(),
                payment.getPaymentStatus(),
                payment.getTransactionReference(),
                payment.getPaidAt(),
                payment.getCreatedAt()
        );
    }
}
