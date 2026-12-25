package com.restro.order.event;

import com.restro.events.order.OrderCreatedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class OrderCreatedEventListener {

    private static final Logger log =
            LoggerFactory.getLogger(OrderCreatedEventListener.class);

    private static final String TOPIC = "restro.order.created";

    private final KafkaTemplate<String, OrderCreatedEvent> kafkaTemplate;

    public OrderCreatedEventListener(
            KafkaTemplate<String, OrderCreatedEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleOrderCreated(OrderCreatedEvent event) {

        kafkaTemplate.send(TOPIC, event.orderId().toString(), event)
                .whenComplete((result, exception) -> {
                    if (exception != null) {
                        log.error("Failed to publish OrderCreatedEvent for orderId: {}",
                                event.orderId(), exception);
                    } else {
                        log.info("OrderCreatedEvent published successfully. orderId: {}",
                                event.orderId());
                    }
                });
    }
}