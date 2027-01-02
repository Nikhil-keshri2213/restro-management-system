package com.restro.notification.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.restro.events.billing.BillPaidEvent;
import com.restro.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class BillPaidEventConsumer {

    private final ObjectMapper objectMapper;
    private final NotificationService notificationService;

    @KafkaListener(
            topics = "restro.billing.bill-paid",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void consume(String message) {

        try {
            BillPaidEvent event =
                    objectMapper.readValue(message, BillPaidEvent.class);

            log.info("Received BillPaidEvent for bill: {}", event.billNumber());

            notificationService.processBillPaidEvent(event);

        } catch (Exception exception) {
            log.error("Failed to process BillPaidEvent: {}", message, exception);
            throw new RuntimeException("BillPaidEvent processing failed", exception);
        }
    }
}