
package com.restro.billing.service;

import com.restro.billing.entities.OutboxEvent;
import com.restro.billing.repository.OutboxEventRepository;

import jakarta.transaction.Transactional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
public class OutboxEventPublisher {

    private static final Logger log =
            LoggerFactory.getLogger(OutboxEventPublisher.class);

    private static final String PENDING = "PENDING";
    private static final String PUBLISHED = "PUBLISHED";

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    public OutboxEventPublisher(
            OutboxEventRepository outboxEventRepository,
            KafkaTemplate<String, String> kafkaTemplate
    ) {
        this.outboxEventRepository = outboxEventRepository;
        this.kafkaTemplate = kafkaTemplate;
    }

    @Scheduled(fixedDelayString = "${restro.outbox.poll-interval:5000}")
    @Transactional
    public void publishPendingEvents() {

        List<OutboxEvent> pendingEvents =
                outboxEventRepository
                        .findTop50ByStatusOrderByCreatedAtAsc(PENDING);

        for (OutboxEvent event : pendingEvents) {

            try {

                kafkaTemplate.send(
                        event.getTopic(),
                        event.getAggregateId().toString(),
                        event.getPayload()
                ).get(10, TimeUnit.SECONDS);

                event.setStatus(PUBLISHED);
                event.setPublishedAt(Instant.now());
                event.setLastError(null);

                outboxEventRepository.save(event);

                log.info(
                        "Outbox event published successfully. Event ID: {}, Topic: {}",
                        event.getId(),
                        event.getTopic()
                );

            } catch (Exception ex) {

                event.setAttempts(
                        event.getAttempts() == null
                                ? 1
                                : event.getAttempts() + 1
                );

                event.setLastError(ex.getMessage());

                outboxEventRepository.save(event);

                log.error(
                        "Failed to publish outbox event. Event ID: {}, Attempt: {}",
                        event.getId(),
                        event.getAttempts(),
                        ex
                );
            }
        }
    }
}
