
package com.restro.notification.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.restro.events.billing.BillPaidEvent;
import com.restro.notification.entities.Notification;
import com.restro.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private static final int MAX_ATTEMPTS = 3;
    private static final long RETRY_DELAY_SECONDS = 60;

    private final NotificationRepository notificationRepository;
    private final EmailService emailService;
    private final InvoicePdfService invoicePdfService;
    private final ObjectMapper objectMapper;

    @Transactional
    public void processBillPaidEvent(BillPaidEvent event) {

        if (notificationRepository.existsByEventId(event.eventId())) {
            log.info("Notification already exists for eventId: {}",
                    event.eventId());
            return;
        }

        String eventPayload;

        try {
            eventPayload = objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException(
                    "Unable to serialize BillPaidEvent", exception);
        }

        Notification notification = Notification.builder()
                .eventId(event.eventId())
                .billId(event.billId())
                .billNumber(event.billNumber())
                .customerName(event.customerName())
                .customerEmail(event.customerEmail())
                .notificationType("BILL_PAID_EMAIL")
                .status("PENDING")
                .attempts(0)
                .eventPayload(eventPayload)
                .createdAt(Instant.now())
                .build();

        notificationRepository.save(notification);

        deliverNotification(notification, event);
    }

    @Transactional
    public void retryFailedNotification(Notification notification) {

        if (!"FAILED".equals(notification.getStatus())
                || notification.getAttempts() >= MAX_ATTEMPTS) {
            return;
        }

        try {
            BillPaidEvent event = objectMapper.readValue(
                    notification.getEventPayload(),
                    BillPaidEvent.class
            );

            deliverNotification(notification, event);

        } catch (Exception exception) {
            markFailure(notification, exception);
        }
    }

    private void deliverNotification(
            Notification notification,
            BillPaidEvent event) {

        try {
            byte[] invoicePdf = invoicePdfService.generateInvoice(event);

            emailService.sendPaymentConfirmation(
                    notification,
                    invoicePdf
            );

            notification.setStatus("SENT");
            notification.setSentAt(Instant.now());
            notification.setLastError(null);
            notification.setNextAttemptAt(null);

            notificationRepository.save(notification);

            log.info("Invoice email sent successfully for bill: {}",
                    notification.getBillNumber());

        } catch (Exception exception) {
            markFailure(notification, exception);
        }
    }

    private void markFailure(
            Notification notification,
            Exception exception) {

        int attempts = notification.getAttempts() + 1;

        notification.setAttempts(attempts);
        notification.setLastError(exception.getMessage());

        if (attempts >= MAX_ATTEMPTS) {
            notification.setStatus("FAILED");
            notification.setNextAttemptAt(null);

            log.error("Maximum email attempts reached for bill: {}",
                    notification.getBillNumber());

        } else {
            notification.setStatus("FAILED");
            notification.setNextAttemptAt(
                    Instant.now().plusSeconds(RETRY_DELAY_SECONDS)
            );

            log.warn("Email attempt {} failed for bill {}. Next retry at {}",
                    attempts,
                    notification.getBillNumber(),
                    notification.getNextAttemptAt());
        }

        notificationRepository.save(notification);
    }
}
