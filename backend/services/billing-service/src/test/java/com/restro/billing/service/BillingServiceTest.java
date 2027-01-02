
package com.restro.billing.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.restro.billing.client.OrderServiceClient;
import com.restro.billing.client.SessionServiceClient;
import com.restro.billing.client.dto.OrderServiceOrderItemResponse;
import com.restro.billing.client.dto.OrderServiceOrderResponse;
import com.restro.billing.client.dto.SessionServiceSessionResponse;
import com.restro.billing.config.BillingProperties;
import com.restro.billing.dto.request.GenerateBillRequest;
import com.restro.billing.dto.request.RecordPaymentRequest;
import com.restro.billing.dto.response.BillResponse;
import com.restro.billing.dto.response.PaymentResponse;
import com.restro.billing.entities.Bill;
import com.restro.billing.entities.BillItem;
import com.restro.billing.entities.OutboxEvent;
import com.restro.billing.entities.Payment;
import com.restro.billing.enums.BillStatus;
import com.restro.billing.enums.PaymentMethod;
import com.restro.billing.enums.PaymentStatus;
import com.restro.billing.exception.BillAlreadyExistsException;
import com.restro.billing.exception.BillNotFoundException;
import com.restro.billing.exception.InvalidBillingOperationException;
import com.restro.billing.repository.BillItemRepository;
import com.restro.billing.repository.BillRepository;
import com.restro.billing.repository.OutboxEventRepository;
import com.restro.billing.repository.PaymentRepository;
import com.restro.events.billing.BillPaidEvent;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BillingServiceTest {

    @Mock
    private BillRepository billRepository;

    @Mock
    private BillItemRepository billItemRepository;

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private OutboxEventRepository outboxEventRepository;

    @Mock
    private OrderServiceClient orderServiceClient;

    @Mock
    private SessionServiceClient sessionServiceClient;

    @Mock
    private BillNumberGenerator billNumberGenerator;

    @Mock
    private BillingProperties billingProperties;

    @Mock
    private ObjectMapper objectMapper;

    @InjectMocks
    private BillingService billingService;

    private UUID restaurantId;
    private UUID sessionId;
    private UUID orderId;
    private UUID billId;
    private UUID tableId;

    @BeforeEach
    void setUp() {
        restaurantId = UUID.randomUUID();
        sessionId = UUID.randomUUID();
        orderId = UUID.randomUUID();
        billId = UUID.randomUUID();
        tableId = UUID.randomUUID();
    }

    // ==========================================
    // GENERATE BILL TESTS
    // ==========================================

    @Test
    void generateBill_shouldCreateBillSuccessfully() {

        GenerateBillRequest request =
                new GenerateBillRequest(restaurantId, sessionId);

        OrderServiceOrderResponse completedOrder =
                createOrder("COMPLETED", "100.00", 2);

        mockValidSession();

        when(billRepository.existsBySessionId(sessionId))
                .thenReturn(false);

        when(orderServiceClient.getOrdersBySessionId(sessionId))
                .thenReturn(List.of(completedOrder));

        when(billingProperties.getTaxRate())
                .thenReturn(new BigDecimal("5.00"));

        when(billNumberGenerator.generate())
                .thenReturn("RST-TEST-001");

        when(billRepository.saveAndFlush(any(Bill.class)))
                .thenAnswer(invocation -> {
                    Bill bill = invocation.getArgument(0);
                    bill.setId(billId);
                    return bill;
                });

        when(billItemRepository.findByBillId(billId))
                .thenReturn(List.of());

        when(paymentRepository.findByBillIdOrderByCreatedAtDesc(billId))
                .thenReturn(List.of());

        BillResponse response = billingService.generateBill(request);

        assertNotNull(response);
        assertEquals(billId, response.id());
        assertEquals("RST-TEST-001", response.billNumber());
        assertEquals("Rahul", response.customerName());
        assertEquals("rahul@example.com", response.customerEmail());
        assertEquals(new BigDecimal("200.00"), response.subtotal());
        assertEquals(new BigDecimal("10.00"), response.taxAmount());
        assertEquals(new BigDecimal("210.00"), response.grandTotal());
        assertEquals(BillStatus.GENERATED, response.status());

        verify(sessionServiceClient).getSession(sessionId);
        verify(billRepository).saveAndFlush(any(Bill.class));
        verify(billItemRepository).saveAll(anyList());
    }

    @Test
    void generateBill_shouldIgnoreNonCompletedOrders() {

        GenerateBillRequest request =
                new GenerateBillRequest(restaurantId, sessionId);

        OrderServiceOrderResponse completedOrder =
                createOrder("COMPLETED", "100.00", 1);

        OrderServiceOrderResponse pendingOrder =
                createOrder("IN_PREPARATION", "500.00", 1);

        mockValidSession();

        when(billRepository.existsBySessionId(sessionId))
                .thenReturn(false);

        when(orderServiceClient.getOrdersBySessionId(sessionId))
                .thenReturn(List.of(completedOrder, pendingOrder));

        when(billingProperties.getTaxRate())
                .thenReturn(BigDecimal.ZERO);

        when(billNumberGenerator.generate())
                .thenReturn("RST-TEST-002");

        when(billRepository.saveAndFlush(any(Bill.class)))
                .thenAnswer(invocation -> {
                    Bill bill = invocation.getArgument(0);
                    bill.setId(billId);
                    return bill;
                });

        when(billItemRepository.findByBillId(billId))
                .thenReturn(List.of());

        when(paymentRepository.findByBillIdOrderByCreatedAtDesc(billId))
                .thenReturn(List.of());

        billingService.generateBill(request);

        ArgumentCaptor<Bill> billCaptor =
                ArgumentCaptor.forClass(Bill.class);

        verify(billRepository).saveAndFlush(billCaptor.capture());

        assertEquals(
                new BigDecimal("100.00"),
                billCaptor.getValue().getSubtotal()
        );

        ArgumentCaptor<List<BillItem>> itemsCaptor =
                ArgumentCaptor.forClass(List.class);

        verify(billItemRepository).saveAll(itemsCaptor.capture());

        assertEquals(1, itemsCaptor.getValue().size());
    }

    @Test
    void generateBill_shouldRejectDuplicateSessionBill() {

        GenerateBillRequest request =
                new GenerateBillRequest(restaurantId, sessionId);

        when(billRepository.existsBySessionId(sessionId))
                .thenReturn(true);

        assertThrows(
                BillAlreadyExistsException.class,
                () -> billingService.generateBill(request)
        );

        verifyNoInteractions(orderServiceClient);
        verifyNoInteractions(sessionServiceClient);
        verify(billRepository, never()).saveAndFlush(any());
    }

    @Test
    void generateBill_shouldRejectWhenNoCompletedOrdersExist() {

        GenerateBillRequest request =
                new GenerateBillRequest(restaurantId, sessionId);

        OrderServiceOrderResponse pendingOrder =
                createOrder("IN_PREPARATION", "100.00", 1);

        mockValidSession();

        when(billRepository.existsBySessionId(sessionId))
                .thenReturn(false);

        when(orderServiceClient.getOrdersBySessionId(sessionId))
                .thenReturn(List.of(pendingOrder));

        assertThrows(
                InvalidBillingOperationException.class,
                () -> billingService.generateBill(request)
        );

        verify(billRepository, never()).saveAndFlush(any());
    }

    @Test
    void generateBill_shouldRejectInvalidTaxRate() {

        GenerateBillRequest request =
                new GenerateBillRequest(restaurantId, sessionId);

        mockValidSession();

        when(billRepository.existsBySessionId(sessionId))
                .thenReturn(false);

        when(orderServiceClient.getOrdersBySessionId(sessionId))
                .thenReturn(List.of(
                        createOrder("COMPLETED", "100.00", 1)
                ));

        when(billingProperties.getTaxRate())
                .thenReturn(new BigDecimal("150.00"));

        assertThrows(
                InvalidBillingOperationException.class,
                () -> billingService.generateBill(request)
        );

        verify(billRepository, never()).saveAndFlush(any());
    }

    // ==========================================
    // PAYMENT TESTS
    // ==========================================

    @Test
    void recordPayment_shouldMarkBillAsPaid() throws Exception {

        Bill bill = createBill(new BigDecimal("100.00"));

        RecordPaymentRequest request =
                new RecordPaymentRequest(
                        new BigDecimal("100.00"),
                        PaymentMethod.UPI,
                        "UPI-TXN-001"
                );

        when(billRepository.findById(billId))
                .thenReturn(Optional.of(bill));

        when(paymentRepository.findByBillIdAndPaymentStatus(
                billId, PaymentStatus.SUCCESS))
                .thenReturn(List.of());

        when(paymentRepository.save(any(Payment.class)))
                .thenAnswer(invocation -> {
                    Payment payment = invocation.getArgument(0);
                    payment.setId(UUID.randomUUID());
                    return payment;
                });

        when(billRepository.save(any(Bill.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(objectMapper.writeValueAsString(any(BillPaidEvent.class)))
                .thenReturn("{\"eventType\":\"BillPaidEvent\"}");

        when(outboxEventRepository.save(any(OutboxEvent.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PaymentResponse response =
                billingService.recordPayment(billId, request);

        assertNotNull(response);
        assertEquals(PaymentStatus.SUCCESS, response.paymentStatus());
        assertEquals(BillStatus.PAID, bill.getStatus());

        verify(paymentRepository).save(any(Payment.class));
        verify(billRepository).save(bill);

        ArgumentCaptor<OutboxEvent> outboxCaptor =
                ArgumentCaptor.forClass(OutboxEvent.class);

        verify(outboxEventRepository).save(outboxCaptor.capture());

        OutboxEvent savedEvent = outboxCaptor.getValue();

        assertEquals("BILL", savedEvent.getAggregateType());
        assertEquals(billId, savedEvent.getAggregateId());
        assertEquals("BillPaidEvent", savedEvent.getEventType());
        assertEquals(
                "restro.billing.bill-paid",
                savedEvent.getTopic()
        );
        assertEquals("PENDING", savedEvent.getStatus());
        assertEquals(0, savedEvent.getAttempts());
        assertNotNull(savedEvent.getPayload());
        assertNotNull(savedEvent.getCreatedAt());
    }

    @Test
    void recordPayment_shouldSupportPartialPayment() {

        Bill bill = createBill(new BigDecimal("100.00"));

        RecordPaymentRequest request =
                new RecordPaymentRequest(
                        new BigDecimal("40.00"),
                        PaymentMethod.CASH,
                        null
                );

        when(billRepository.findById(billId))
                .thenReturn(Optional.of(bill));

        when(paymentRepository.findByBillIdAndPaymentStatus(
                billId, PaymentStatus.SUCCESS))
                .thenReturn(List.of());

        when(paymentRepository.save(any(Payment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(billRepository.save(any(Bill.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        billingService.recordPayment(billId, request);

        assertEquals(BillStatus.PARTIALLY_PAID, bill.getStatus());

        verify(outboxEventRepository, never()).save(any());
    }

    @Test
    void recordPayment_shouldRejectOverpayment() {

        Bill bill = createBill(new BigDecimal("100.00"));

        RecordPaymentRequest request =
                new RecordPaymentRequest(
                        new BigDecimal("150.00"),
                        PaymentMethod.UPI,
                        "UPI-TXN-002"
                );

        when(billRepository.findById(billId))
                .thenReturn(Optional.of(bill));

        when(paymentRepository.findByBillIdAndPaymentStatus(
                billId, PaymentStatus.SUCCESS))
                .thenReturn(List.of());

        assertThrows(
                InvalidBillingOperationException.class,
                () -> billingService.recordPayment(billId, request)
        );

        verify(paymentRepository, never()).save(any());
        verify(outboxEventRepository, never()).save(any());
    }

    @Test
    void recordPayment_shouldRejectPaymentForPaidBill() {

        Bill bill = createBill(new BigDecimal("100.00"));
        bill.setStatus(BillStatus.PAID);

        RecordPaymentRequest request =
                new RecordPaymentRequest(
                        new BigDecimal("10.00"),
                        PaymentMethod.CASH,
                        null
                );

        when(billRepository.findById(billId))
                .thenReturn(Optional.of(bill));

        assertThrows(
                InvalidBillingOperationException.class,
                () -> billingService.recordPayment(billId, request)
        );

        verify(paymentRepository, never()).save(any());
        verify(outboxEventRepository, never()).save(any());
    }

    @Test
    void recordPayment_shouldRejectPaymentForCancelledBill() {

        Bill bill = createBill(new BigDecimal("100.00"));
        bill.setStatus(BillStatus.CANCELLED);

        RecordPaymentRequest request =
                new RecordPaymentRequest(
                        new BigDecimal("10.00"),
                        PaymentMethod.CASH,
                        null
                );

        when(billRepository.findById(billId))
                .thenReturn(Optional.of(bill));

        assertThrows(
                InvalidBillingOperationException.class,
                () -> billingService.recordPayment(billId, request)
        );

        verify(paymentRepository, never()).save(any());
        verify(outboxEventRepository, never()).save(any());
    }

    // ==========================================
    // RETRIEVAL TESTS
    // ==========================================

    @Test
    void getBillById_shouldThrowWhenBillDoesNotExist() {

        when(billRepository.findById(billId))
                .thenReturn(Optional.empty());

        assertThrows(
                BillNotFoundException.class,
                () -> billingService.getBillById(billId)
        );
    }

    @Test
    void getBillBySessionId_shouldThrowWhenBillDoesNotExist() {

        when(billRepository.findBySessionId(sessionId))
                .thenReturn(Optional.empty());

        assertThrows(
                BillNotFoundException.class,
                () -> billingService.getBillBySessionId(sessionId)
        );
    }

    // ==========================================
    // TEST HELPERS
    // ==========================================

    private void mockValidSession() {

        SessionServiceSessionResponse session =
                new SessionServiceSessionResponse(
                        sessionId,
                        tableId,
                        "Rahul",
                        "rahul@example.com",
                        2,
                        "ACTIVE",
                        Instant.now(),
                        Instant.now(),
                        false,
                        null
                );

        when(sessionServiceClient.getSession(sessionId))
                .thenReturn(session);
    }

    private OrderServiceOrderResponse createOrder(
            String status,
            String unitPrice,
            int quantity
    ) {

        BigDecimal price = new BigDecimal(unitPrice);

        OrderServiceOrderItemResponse item =
                new OrderServiceOrderItemResponse(
                        UUID.randomUUID(),
                        "MENU-001",
                        "Paneer Tikka",
                        quantity,
                        price,
                        price.multiply(BigDecimal.valueOf(quantity)),
                        null,
                        null
                );

        return new OrderServiceOrderResponse(
                orderId,
                restaurantId,
                sessionId,
                UUID.randomUUID(),
                status,
                List.of(item),
                price.multiply(BigDecimal.valueOf(quantity)),
                null,
                null
        );
    }

    private Bill createBill(BigDecimal grandTotal) {

        return Bill.builder()
                .id(billId)
                .billNumber("RST-TEST-001")
                .restaurantId(restaurantId)
                .sessionId(sessionId)
                .customerName("Rahul")
                .customerEmail("rahul@example.com")
                .subtotal(grandTotal)
                .taxAmount(BigDecimal.ZERO)
                .discountAmount(BigDecimal.ZERO)
                .grandTotal(grandTotal)
                .status(BillStatus.GENERATED)
                .build();
    }
}
