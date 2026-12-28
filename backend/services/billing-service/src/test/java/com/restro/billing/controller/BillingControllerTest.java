
package com.restro.billing.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.restro.billing.dto.request.GenerateBillRequest;
import com.restro.billing.dto.request.RecordPaymentRequest;
import com.restro.billing.dto.response.BillResponse;
import com.restro.billing.dto.response.PaymentResponse;
import com.restro.billing.enums.BillStatus;
import com.restro.billing.enums.PaymentMethod;
import com.restro.billing.enums.PaymentStatus;
// import com.restro.billing.exception.BillAlreadyExistsException;
import com.restro.billing.exception.BillNotFoundException;
// import com.restro.billing.exception.ExternalServiceException;
import com.restro.billing.exception.InvalidBillingOperationException;
import com.restro.billing.service.BillingService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class BillingControllerTest {

    @Mock
    private BillingService billingService;

    private MockMvc mockMvc;

    private ObjectMapper objectMapper;

    private UUID billId;
    private UUID sessionId;
    private UUID restaurantId;

    @BeforeEach
    void setUp() {

        mockMvc = MockMvcBuilders
                .standaloneSetup(new BillingController(billingService))
                .setControllerAdvice(
                        new com.restro.billing.exception.GlobalExceptionHandler()
                )
                .build();

        objectMapper = new ObjectMapper()
                .findAndRegisterModules();

        billId = UUID.randomUUID();
        sessionId = UUID.randomUUID();
        restaurantId = UUID.randomUUID();
    }

    // ==========================================
    // GENERATE BILL
    // ==========================================

    @Test
    void generateBill_shouldReturnCreated() throws Exception {

        GenerateBillRequest request =
                new GenerateBillRequest(restaurantId, sessionId);

        BillResponse response = createBillResponse();

        when(billingService.generateBill(any(GenerateBillRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/v1/billing/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(billId.toString()))
                .andExpect(jsonPath("$.billNumber").value("RST-TEST-001"))
                .andExpect(jsonPath("$.status").value("GENERATED"));

        verify(billingService).generateBill(any(GenerateBillRequest.class));
    }

    @Test
    void generateBill_shouldReturnBadRequestForMissingFields()
            throws Exception {

        String request = """
                {
                    "restaurantId": null,
                    "sessionId": null
                }
                """;

        mockMvc.perform(post("/api/v1/billing/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(billingService);
    }

    // ==========================================
    // GET BILL BY ID
    // ==========================================

    @Test
    void getBillById_shouldReturnBill() throws Exception {

        when(billingService.getBillById(billId))
                .thenReturn(createBillResponse());

        mockMvc.perform(get("/api/v1/billing/{billId}", billId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(billId.toString()))
                .andExpect(jsonPath("$.billNumber").value("RST-TEST-001"))
                .andExpect(jsonPath("$.grandTotal").value(105.00));

        verify(billingService).getBillById(billId);
    }

    @Test
    void getBillById_shouldReturnNotFound() throws Exception {

        when(billingService.getBillById(billId))
                .thenThrow(new BillNotFoundException(billId));

        mockMvc.perform(get("/api/v1/billing/{billId}", billId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message")
                        .value("Bill not found: " + billId));
    }

    // ==========================================
    // GET BILL BY SESSION ID
    // ==========================================

    @Test
    void getBillBySessionId_shouldReturnBill() throws Exception {

        when(billingService.getBillBySessionId(sessionId))
                .thenReturn(createBillResponse());

        mockMvc.perform(get("/api/v1/billing/session/{sessionId}", sessionId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId").value(sessionId.toString()));

        verify(billingService).getBillBySessionId(sessionId);
    }

    @Test
    void getBillBySessionId_shouldReturnNotFound() throws Exception {

        when(billingService.getBillBySessionId(sessionId))
                .thenThrow(new BillNotFoundException(
                        "Bill not found for session: " + sessionId
                ));

        mockMvc.perform(get("/api/v1/billing/session/{sessionId}", sessionId))
                .andExpect(status().isNotFound());
    }

    // ==========================================
    // RECORD PAYMENT
    // ==========================================

    @Test
    void recordPayment_shouldReturnCreated() throws Exception {

        RecordPaymentRequest request =
                new RecordPaymentRequest(
                        new BigDecimal("105.00"),
                        PaymentMethod.UPI,
                        "UPI-TXN-001"
                );

        PaymentResponse response = createPaymentResponse();

        when(billingService.recordPayment(
                eq(billId),
                any(RecordPaymentRequest.class)
        )).thenReturn(response);

        mockMvc.perform(post("/api/v1/billing/{billId}/payments", billId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.billId").value(billId.toString()))
                .andExpect(jsonPath("$.amount").value(105.00))
                .andExpect(jsonPath("$.paymentStatus").value("SUCCESS"));

        verify(billingService).recordPayment(
                eq(billId),
                any(RecordPaymentRequest.class)
        );
    }

    @Test
    void recordPayment_shouldReturnBadRequestForInvalidAmount()
            throws Exception {

        String request = """
                {
                    "amount": 0,
                    "paymentMethod": "UPI",
                    "transactionReference": "UPI-TXN-002"
                }
                """;

        mockMvc.perform(post("/api/v1/billing/{billId}/payments", billId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(billingService);
    }

    @Test
    void recordPayment_shouldReturnBadRequestForInvalidOperation()
            throws Exception {

        RecordPaymentRequest request =
                new RecordPaymentRequest(
                        new BigDecimal("200.00"),
                        PaymentMethod.UPI,
                        "UPI-TXN-003"
                );

        when(billingService.recordPayment(
                eq(billId),
                any(RecordPaymentRequest.class)
        )).thenThrow(new InvalidBillingOperationException(
                "Payment exceeds the remaining bill amount"
        ));

        mockMvc.perform(post("/api/v1/billing/{billId}/payments", billId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Payment exceeds the remaining bill amount"));
    }

    // ==========================================
    // GET PAYMENT HISTORY
    // ==========================================

    @Test
    void getPaymentsByBillId_shouldReturnPaymentHistory()
            throws Exception {

        when(billingService.getPaymentsByBillId(billId))
                .thenReturn(List.of(createPaymentResponse()));

        mockMvc.perform(get("/api/v1/billing/{billId}/payments", billId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].amount").value(105.00))
                .andExpect(jsonPath("$[0].paymentMethod").value("UPI"));

        verify(billingService).getPaymentsByBillId(billId);
    }

    @Test
    void getPaymentsByBillId_shouldReturnEmptyList() throws Exception {

        when(billingService.getPaymentsByBillId(billId))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/v1/billing/{billId}/payments", billId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    // ==========================================
    // TEST HELPERS
    // ==========================================

    private BillResponse createBillResponse() {

        return new BillResponse(
                billId,
                "RST-TEST-001",
                restaurantId,
                sessionId,
                new BigDecimal("100.00"),
                new BigDecimal("5.00"),
                BigDecimal.ZERO,
                new BigDecimal("105.00"),
                BillStatus.GENERATED,
                List.of(),
                List.of(),
                Instant.now(),
                Instant.now()
        );
    }

    private PaymentResponse createPaymentResponse() {

        return new PaymentResponse(
                UUID.randomUUID(),
                billId,
                new BigDecimal("105.00"),
                PaymentMethod.UPI,
                PaymentStatus.SUCCESS,
                "UPI-TXN-001",
                Instant.now(),
                Instant.now()
        );
    }
}
