
package com.restro.kitchen.event;

import com.restro.events.order.OrderCreatedEvent;
import com.restro.kitchen.entities.KitchenTicket;
import com.restro.kitchen.enums.KitchenOrderStatus;
import com.restro.kitchen.repository.KitchenTicketRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderCreatedEventConsumerTest {

    @Mock
    private KitchenTicketRepository kitchenTicketRepository;

    @InjectMocks
    private OrderCreatedEventConsumer consumer;

    private OrderCreatedEvent event;

    private UUID orderId;
    private UUID restaurantId;
    private UUID sessionId;
    private UUID tableId;
    private Instant createdAt;

    @BeforeEach
    void setUp() {
        orderId = UUID.randomUUID();
        restaurantId = UUID.randomUUID();
        sessionId = UUID.randomUUID();
        tableId = UUID.randomUUID();
        createdAt = Instant.parse("2026-12-25T10:00:00Z");

        OrderCreatedEvent.OrderItem item =
                new OrderCreatedEvent.OrderItem(
                        "menu-101",
                        "Chicken Biryani",
                        2,
                        new BigDecimal("299.00"),
                        new BigDecimal("598.00")
                );

        event = new OrderCreatedEvent(
                UUID.randomUUID(),
                orderId,
                restaurantId,
                sessionId,
                tableId,
                List.of(item),
                new BigDecimal("598.00"),
                createdAt
        );
    }

    @Test
    void consumeOrderCreatedEvent_shouldCreateKitchenTicket() {

        when(kitchenTicketRepository.existsByOrderId(orderId))
                .thenReturn(false);

        consumer.consumeOrderCreatedEvent(event);

        ArgumentCaptor<KitchenTicket> captor =
                ArgumentCaptor.forClass(KitchenTicket.class);

        verify(kitchenTicketRepository).save(captor.capture());

        KitchenTicket savedTicket = captor.getValue();

        assertEquals(orderId, savedTicket.getOrderId());
        assertEquals(restaurantId, savedTicket.getRestaurantId());
        assertEquals(sessionId, savedTicket.getSessionId());
        assertEquals(tableId, savedTicket.getTableId());

        assertEquals(
                KitchenOrderStatus.CONFIRMED,
                savedTicket.getStatus()
        );

        assertEquals(createdAt, savedTicket.getCreatedAt());
        assertNotNull(savedTicket.getUpdatedAt());

        assertEquals(
                new BigDecimal("598.00"),
                savedTicket.getSubtotal()
        );

        assertEquals(1, savedTicket.getItems().size());

        assertEquals("menu-101",
                savedTicket.getItems().get(0).getMenuItemId());

        assertEquals("Chicken Biryani",
                savedTicket.getItems().get(0).getItemName());

        assertEquals(2,
                savedTicket.getItems().get(0).getQuantity());

        assertEquals(
                new BigDecimal("299.00"),
                savedTicket.getItems().get(0).getUnitPrice()
        );

        assertEquals(
                new BigDecimal("598.00"),
                savedTicket.getItems().get(0).getLineTotal()
        );
    }

    @Test
    void consumeOrderCreatedEvent_shouldIgnoreExistingOrder() {

        when(kitchenTicketRepository.existsByOrderId(orderId))
                .thenReturn(true);

        consumer.consumeOrderCreatedEvent(event);

        verify(kitchenTicketRepository)
                .existsByOrderId(orderId);

        verify(kitchenTicketRepository, never())
                .save(any(KitchenTicket.class));
    }

    @Test
    void consumeOrderCreatedEvent_shouldIgnoreDuplicateKeyException() {

        when(kitchenTicketRepository.existsByOrderId(orderId))
                .thenReturn(false);

        when(kitchenTicketRepository.save(any(KitchenTicket.class)))
                .thenThrow(new DuplicateKeyException("Duplicate order"));

        assertDoesNotThrow(
                () -> consumer.consumeOrderCreatedEvent(event)
        );

        verify(kitchenTicketRepository)
                .save(any(KitchenTicket.class));
    }

    @Test
    void consumeOrderCreatedEvent_shouldNotSaveWhenOrderAlreadyExists() {

        when(kitchenTicketRepository.existsByOrderId(orderId))
                .thenReturn(true);

        consumer.consumeOrderCreatedEvent(event);

        verify(kitchenTicketRepository, times(1))
                .existsByOrderId(orderId);

        verifyNoMoreInteractions(kitchenTicketRepository);
    }
}
