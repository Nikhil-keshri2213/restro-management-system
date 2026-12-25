package com.restro.kitchen.event;

import com.restro.events.order.OrderCreatedEvent;
import com.restro.kitchen.entities.KitchenTicket;
import com.restro.kitchen.entities.KitchenTicketItem;
import com.restro.kitchen.enums.KitchenOrderStatus;
import com.restro.kitchen.repository.KitchenTicketRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class OrderCreatedEventConsumer {

    private static final Logger log =
            LoggerFactory.getLogger(OrderCreatedEventConsumer.class);

    private final KitchenTicketRepository kitchenTicketRepository;

    public OrderCreatedEventConsumer(
            KitchenTicketRepository kitchenTicketRepository) {
        this.kitchenTicketRepository = kitchenTicketRepository;
    }

    @KafkaListener(
            topics = "restro.order.created",
            groupId = "kitchen-service-group"
    )
    public void consumeOrderCreatedEvent(OrderCreatedEvent event) {

        if (kitchenTicketRepository.existsByOrderId(event.orderId())) {
            log.info("Kitchen ticket already exists for orderId: {}",
                    event.orderId());
            return;
        }

        KitchenTicket ticket = KitchenTicket.builder()
                .orderId(event.orderId())
                .restaurantId(event.restaurantId())
                .sessionId(event.sessionId())
                .tableId(event.tableId())
                .items(event.items().stream()
                        .map(this::mapItem)
                        .toList())
                .subtotal(event.subtotal())
                .status(KitchenOrderStatus.CONFIRMED)
                .createdAt(event.createdAt())
                .updatedAt(Instant.now())
                .build();

        try {
            kitchenTicketRepository.save(ticket);

            log.info("Kitchen ticket created successfully for orderId: {}",
                    event.orderId());

        } catch (DuplicateKeyException exception) {
            // Handles concurrent duplicate deliveries protected by the unique index.
            log.info("Duplicate OrderCreatedEvent ignored for orderId: {}",
                    event.orderId());
        }
    }

    private KitchenTicketItem mapItem(OrderCreatedEvent.OrderItem item) {
        return KitchenTicketItem.builder()
                .menuItemId(item.menuItemId())
                .itemName(item.itemName())
                .quantity(item.quantity())
                .unitPrice(item.unitPrice())
                .lineTotal(item.lineTotal())
                .build();
    }
}