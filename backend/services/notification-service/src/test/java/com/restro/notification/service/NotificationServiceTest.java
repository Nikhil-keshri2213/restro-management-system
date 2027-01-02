
package com.restro.notification.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.restro.events.billing.BillPaidEvent;
import com.restro.events.billing.BillPaidItem;
import com.restro.notification.entities.Notification;
import com.restro.notification.repository.NotificationRepository;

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
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private EmailService emailService;

    @Mock
    private InvoicePdfService invoicePdfService;

    @Mock
    private ObjectMapper objectMapper;

    @InjectMocks
    private NotificationService notificationService;

    private BillPaidEvent event;

    @BeforeEach
    void setUp() throws Exception {

        BillPaidItem item = new BillPaidItem(
                "Paneer Pizza",
                2,
                new BigDecimal("150.00"),
                new BigDecimal("300.00")
        );

        event = new BillPaidEvent(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "RST-20261231-TEST1234",
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Test Customer",
                "test@example.com",
                new BigDecimal("300.00"),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                new BigDecimal("300.00"),
                List.of(item),
                UUID.randomUUID(),
                new BigDecimal("300.00"),
                "UPI",
                "SUCCESS",
                Instant.now()
        );

        lenient()
                .when(objectMapper.writeValueAsString(
                        any(BillPaidEvent.class)))
                .thenReturn("{\"eventId\":\"test-event\"}");
    }

    private Notification createFailedNotification(int attempts) {

        return Notification.builder()
                .id(UUID.randomUUID())
                .eventId(event.eventId())
                .billId(event.billId())
                .billNumber(event.billNumber())
                .customerName(event.customerName())
                .customerEmail(event.customerEmail())
                .notificationType("BILL_PAID_EMAIL")
                .status("FAILED")
                .attempts(attempts)
                .eventPayload("{\"eventId\":\"test-event\"}")
                .lastError("Previous email attempt failed")
                .createdAt(Instant.now())
                .nextAttemptAt(Instant.now())
                .build();
    }

    // Original tests

    @Test
    void shouldCreateNotificationAndSendInvoiceSuccessfully()
            throws Exception {

        when(invoicePdfService.generateInvoice(event))
                .thenReturn(new byte[]{1, 2, 3});

        notificationService.processBillPaidEvent(event);

        ArgumentCaptor<Notification> captor =
                ArgumentCaptor.forClass(Notification.class);

        verify(notificationRepository, times(2))
                .save(captor.capture());

        Notification savedNotification =
                captor.getAllValues().get(1);

        assertEquals("SENT", savedNotification.getStatus());
        assertEquals(event.billNumber(),
                savedNotification.getBillNumber());
        assertEquals(event.customerEmail(),
                savedNotification.getCustomerEmail());
        assertNotNull(savedNotification.getSentAt());
        assertNull(savedNotification.getLastError());

        verify(invoicePdfService).generateInvoice(event);

        verify(emailService).sendPaymentConfirmation(
                any(Notification.class),
                any(byte[].class)
        );
    }

    @Test
    void shouldMarkNotificationFailedWhenEmailSendingFails()
            throws Exception {

        when(invoicePdfService.generateInvoice(event))
                .thenReturn(new byte[]{1, 2, 3});

        doThrow(new RuntimeException("SMTP connection failed"))
                .when(emailService)
                .sendPaymentConfirmation(
                        any(Notification.class),
                        any(byte[].class)
                );

        notificationService.processBillPaidEvent(event);

        ArgumentCaptor<Notification> captor =
                ArgumentCaptor.forClass(Notification.class);

        verify(notificationRepository, times(2))
                .save(captor.capture());

        Notification failedNotification =
                captor.getAllValues().get(1);

        assertEquals("FAILED", failedNotification.getStatus());
        assertEquals(1, failedNotification.getAttempts());
        assertEquals("SMTP connection failed",
                failedNotification.getLastError());
        assertNotNull(failedNotification.getNextAttemptAt());

        verify(emailService).sendPaymentConfirmation(
                any(Notification.class),
                any(byte[].class)
        );
    }

    @Test
    void shouldNotSendDuplicateNotification() throws Exception {

        when(notificationRepository.existsByEventId(event.eventId()))
                .thenReturn(true);

        notificationService.processBillPaidEvent(event);

        verify(notificationRepository, never()).save(any());
        verify(invoicePdfService, never()).generateInvoice(any());
        verifyNoInteractions(emailService);
    }

    @Test
    void shouldMarkNotificationFailedWhenPdfGenerationFails()
            throws Exception {

        when(invoicePdfService.generateInvoice(event))
                .thenThrow(new RuntimeException("PDF generation failed"));

        notificationService.processBillPaidEvent(event);

        ArgumentCaptor<Notification> captor =
                ArgumentCaptor.forClass(Notification.class);

        verify(notificationRepository, times(2))
                .save(captor.capture());

        Notification failedNotification =
                captor.getAllValues().get(1);

        assertEquals("FAILED", failedNotification.getStatus());
        assertEquals(1, failedNotification.getAttempts());
        assertEquals("PDF generation failed",
                failedNotification.getLastError());
        assertNotNull(failedNotification.getNextAttemptAt());

        verifyNoInteractions(emailService);
    }

    // Retry-specific tests

    @Test
    void shouldRetryFailedNotificationSuccessfully()
            throws Exception {

        Notification notification = createFailedNotification(1);

        when(objectMapper.readValue(
                notification.getEventPayload(),
                BillPaidEvent.class
        )).thenReturn(event);

        when(invoicePdfService.generateInvoice(event))
                .thenReturn(new byte[]{1, 2, 3});

        notificationService.retryFailedNotification(notification);

        assertEquals("SENT", notification.getStatus());
        assertEquals(1, notification.getAttempts());
        assertNotNull(notification.getSentAt());
        assertNull(notification.getLastError());
        assertNull(notification.getNextAttemptAt());

        verify(emailService).sendPaymentConfirmation(
                notification,
                new byte[]{1, 2, 3}
        );

        verify(notificationRepository).save(notification);
    }

    @Test
    void shouldScheduleNextRetryWhenEmailSendingFails()
            throws Exception {

        Notification notification = createFailedNotification(1);

        when(objectMapper.readValue(
                notification.getEventPayload(),
                BillPaidEvent.class
        )).thenReturn(event);

        when(invoicePdfService.generateInvoice(event))
                .thenReturn(new byte[]{1, 2, 3});

        doThrow(new RuntimeException("SMTP connection failed"))
                .when(emailService)
                .sendPaymentConfirmation(
                        notification,
                        new byte[]{1, 2, 3}
                );

        Instant beforeRetry = Instant.now();

        notificationService.retryFailedNotification(notification);

        Instant afterRetry = Instant.now();

        assertEquals("FAILED", notification.getStatus());
        assertEquals(2, notification.getAttempts());
        assertEquals("SMTP connection failed",
                notification.getLastError());

        assertNotNull(notification.getNextAttemptAt());

        assertTrue(
                !notification.getNextAttemptAt().isBefore(
                        beforeRetry.plusSeconds(60))
                        && !notification.getNextAttemptAt().isAfter(
                        afterRetry.plusSeconds(60))
        );

        verify(notificationRepository).save(notification);
    }

    @Test
    void shouldNotRetryWhenMaximumAttemptsReached()
            throws Exception {

        Notification notification = createFailedNotification(3);

        notificationService.retryFailedNotification(notification);

        assertEquals("FAILED", notification.getStatus());
        assertEquals(3, notification.getAttempts());

        verifyNoInteractions(objectMapper);
        verifyNoInteractions(invoicePdfService);
        verifyNoInteractions(emailService);
        verify(notificationRepository, never()).save(any());
    }
}
