
package com.restro.kitchen.service;

import com.restro.kitchen.client.OrderServiceClient;
import com.restro.kitchen.entities.KitchenTicket;
import com.restro.kitchen.entities.KitchenTicketItem;
import com.restro.kitchen.enums.KitchenOrderStatus;
import com.restro.kitchen.exception.ExternalServiceException;
import com.restro.kitchen.exception.KitchenTicketNotFoundException;
import com.restro.kitchen.repository.KitchenTicketRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
class KitchenTicketServiceTest {

    @Mock
    private KitchenTicketRepository repository;

    @Mock
    private OrderServiceClient orderServiceClient;

    @InjectMocks
    private KitchenTicketService kitchenTicketService;

    private UUID orderId;
    private UUID restaurantId;
    private KitchenTicket ticket;

    @BeforeEach
    void setUp() {

        orderId = UUID.randomUUID();
        restaurantId = UUID.randomUUID();

        KitchenTicketItem item = KitchenTicketItem.builder()
                .menuItemId("menu-101")
                .itemName("Paneer Butter Masala")
                .quantity(2)
                .unitPrice(new BigDecimal("249.00"))
                .lineTotal(new BigDecimal("498.00"))
                .build();

        ticket = KitchenTicket.builder()
                .id("ticket-101")
                .orderId(orderId)
                .restaurantId(restaurantId)
                .sessionId(UUID.randomUUID())
                .tableId(UUID.randomUUID())
                .items(List.of(item))
                .subtotal(new BigDecimal("498.00"))
                .status(KitchenOrderStatus.CONFIRMED)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
    }

    @Test
    void getTicketsByRestaurant_shouldReturnTickets() {

        when(repository.findByRestaurantIdOrderByCreatedAtDesc(restaurantId))
                .thenReturn(List.of(ticket));

        var result = kitchenTicketService.getTicketsByRestaurant(restaurantId);

        assertEquals(1, result.size());
        assertEquals(orderId, result.get(0).orderId());
        assertEquals(KitchenOrderStatus.CONFIRMED, result.get(0).status());
        assertEquals(1, result.get(0).items().size());
        assertEquals("Paneer Butter Masala",
                result.get(0).items().get(0).itemName());
    }

    @Test
    void getTicketsByRestaurantAndStatus_shouldReturnFilteredTickets() {

        when(repository.findByRestaurantIdAndStatusOrderByCreatedAtAsc(
                restaurantId, KitchenOrderStatus.CONFIRMED))
                .thenReturn(List.of(ticket));

        var result = kitchenTicketService.getTicketsByRestaurantAndStatus(
                restaurantId, KitchenOrderStatus.CONFIRMED);

        assertEquals(1, result.size());
        assertEquals(KitchenOrderStatus.CONFIRMED, result.get(0).status());
    }

    @Test
    void getTicketByOrderId_shouldReturnTicket() {

        when(repository.findByOrderId(orderId))
                .thenReturn(Optional.of(ticket));

        var result = kitchenTicketService.getTicketByOrderId(orderId);

        assertEquals(orderId, result.orderId());
        assertEquals(KitchenOrderStatus.CONFIRMED, result.status());
        assertEquals(new BigDecimal("498.00"), result.subtotal());
    }

    @Test
    void getTicketByOrderId_shouldThrowWhenTicketDoesNotExist() {

        when(repository.findByOrderId(orderId))
                .thenReturn(Optional.empty());

        assertThrows(
                KitchenTicketNotFoundException.class,
                () -> kitchenTicketService.getTicketByOrderId(orderId)
        );
    }

    @Test
    void updateTicketStatus_shouldUpdateOrderAndKitchenTicket() {

        when(repository.findByOrderId(orderId))
                .thenReturn(Optional.of(ticket));

        when(repository.save(any(KitchenTicket.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var result = kitchenTicketService.updateTicketStatus(
                orderId, KitchenOrderStatus.IN_PREPARATION);

        assertEquals(
                KitchenOrderStatus.IN_PREPARATION,
                result.status()
        );

        verify(orderServiceClient).updateOrderStatus(
                orderId, KitchenOrderStatus.IN_PREPARATION);

        verify(repository).save(ticket);
    }

    @Test
    void updateTicketStatus_shouldRejectInvalidTransition() {

        ticket.setStatus(KitchenOrderStatus.COMPLETED);

        when(repository.findByOrderId(orderId))
                .thenReturn(Optional.of(ticket));

        assertThrows(
                IllegalArgumentException.class,
                () -> kitchenTicketService.updateTicketStatus(
                        orderId, KitchenOrderStatus.IN_PREPARATION)
        );

        verifyNoInteractions(orderServiceClient);
        verify(repository, never()).save(any(KitchenTicket.class));
    }

    @Test
    void updateTicketStatus_shouldNotSaveWhenOrderServiceFails() {

        when(repository.findByOrderId(orderId))
                .thenReturn(Optional.of(ticket));

        doThrow(new ExternalServiceException(
                "Order Service unavailable",
                new RuntimeException("Connection refused")
        )).when(orderServiceClient).updateOrderStatus(
                orderId, KitchenOrderStatus.IN_PREPARATION);

        assertThrows(
                ExternalServiceException.class,
                () -> kitchenTicketService.updateTicketStatus(
                        orderId, KitchenOrderStatus.IN_PREPARATION)
        );

        assertEquals(KitchenOrderStatus.CONFIRMED, ticket.getStatus());

        verify(orderServiceClient).updateOrderStatus(
                orderId, KitchenOrderStatus.IN_PREPARATION);

        verify(repository, never()).save(any(KitchenTicket.class));
    }

    @Test
    void updateTicketStatus_shouldThrowWhenTicketDoesNotExist() {

        when(repository.findByOrderId(orderId))
                .thenReturn(Optional.empty());

        assertThrows(
                KitchenTicketNotFoundException.class,
                () -> kitchenTicketService.updateTicketStatus(
                        orderId, KitchenOrderStatus.IN_PREPARATION)
        );

        verifyNoInteractions(orderServiceClient);
        verify(repository, never()).save(any(KitchenTicket.class));
    }
}
