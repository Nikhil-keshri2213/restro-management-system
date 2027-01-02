
package com.restro.notification.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.restro.events.billing.BillPaidEvent;
import com.restro.events.billing.BillPaidItem;
import com.restro.notification.service.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BillPaidEventConsumerTest {

    private ObjectMapper objectMapper;
    private NotificationService notificationService;
    private BillPaidEventConsumer consumer;

    private BillPaidEvent event;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper()
                .findAndRegisterModules();

        notificationService = mock(NotificationService.class);

        consumer = new BillPaidEventConsumer(
                objectMapper,
                notificationService
        );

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
    }

    @Test
    void shouldDeserializeEventAndProcessNotification()
            throws Exception {

        String message = objectMapper.writeValueAsString(event);

        consumer.consume(message);

        verify(notificationService, times(1))
                .processBillPaidEvent(argThat(received ->
                        received.eventId().equals(event.eventId())
                        && received.billNumber().equals(event.billNumber())
                        && received.customerEmail().equals(event.customerEmail())
                ));
    }

    @Test
    void shouldThrowExceptionWhenMessageIsInvalid() {

        String invalidMessage = "{ invalid-json ";

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> consumer.consume(invalidMessage)
        );

        assertEquals(
                "BillPaidEvent processing failed",
                exception.getMessage()
        );

        verifyNoInteractions(notificationService);
    }

    @Test
    void shouldPropagateNotificationProcessingFailure()
            throws Exception {

        String message = objectMapper.writeValueAsString(event);

        doThrow(new RuntimeException("Notification processing failed"))
                .when(notificationService)
                .processBillPaidEvent(any(BillPaidEvent.class));

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> consumer.consume(message)
        );

        assertEquals(
                "BillPaidEvent processing failed",
                exception.getMessage()
        );

        assertNotNull(exception.getCause());

        verify(notificationService, times(1))
                .processBillPaidEvent(any(BillPaidEvent.class));
    }
}
