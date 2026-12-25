
package com.restro.kitchen.controller;

import com.restro.kitchen.dto.response.KitchenTicketItemResponse;
import com.restro.kitchen.dto.response.KitchenTicketResponse;
import com.restro.kitchen.enums.KitchenOrderStatus;
import com.restro.kitchen.exception.KitchenTicketNotFoundException;
import com.restro.kitchen.service.KitchenTicketService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(KitchenTicketController.class)
class KitchenTicketControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private KitchenTicketService kitchenTicketService;

    private UUID orderId;
    private UUID restaurantId;
    private KitchenTicketResponse ticketResponse;

    @BeforeEach
    void setUp() {

        orderId = UUID.randomUUID();
        restaurantId = UUID.randomUUID();

        KitchenTicketItemResponse item =
                new KitchenTicketItemResponse(
                        "menu-101",
                        "Paneer Butter Masala",
                        2,
                        new BigDecimal("249.00"),
                        new BigDecimal("498.00")
                );

        ticketResponse = new KitchenTicketResponse(
                "ticket-101",
                orderId,
                restaurantId,
                UUID.randomUUID(),
                UUID.randomUUID(),
                List.of(item),
                new BigDecimal("498.00"),
                KitchenOrderStatus.CONFIRMED,
                Instant.now(),
                Instant.now()
        );
    }

    @Test
    void getTicketsByRestaurant_shouldReturn200() throws Exception {

        when(kitchenTicketService.getTicketsByRestaurant(restaurantId))
                .thenReturn(List.of(ticketResponse));

        mockMvc.perform(get(
                        "/api/v1/kitchen/tickets/restaurant/{restaurantId}",
                        restaurantId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].orderId").value(orderId.toString()))
                .andExpect(jsonPath("$[0].status").value("CONFIRMED"));

        verify(kitchenTicketService).getTicketsByRestaurant(restaurantId);
    }

    @Test
    void getTicketsByStatus_shouldReturn200() throws Exception {

        when(kitchenTicketService.getTicketsByRestaurantAndStatus(
                restaurantId, KitchenOrderStatus.CONFIRMED))
                .thenReturn(List.of(ticketResponse));

        mockMvc.perform(get(
                        "/api/v1/kitchen/tickets/restaurant/{restaurantId}/status/CONFIRMED",
                        restaurantId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("CONFIRMED"));
    }

    @Test
    void getTicketByOrderId_shouldReturn200() throws Exception {

        when(kitchenTicketService.getTicketByOrderId(orderId))
                .thenReturn(ticketResponse);

        mockMvc.perform(get(
                        "/api/v1/kitchen/tickets/order/{orderId}",
                        orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value(orderId.toString()))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.items[0].itemName")
                        .value("Paneer Butter Masala"));
    }

    @Test
    void getTicketByOrderId_whenNotFound_shouldReturn404()
            throws Exception {

        when(kitchenTicketService.getTicketByOrderId(orderId))
                .thenThrow(new KitchenTicketNotFoundException(
                        "Kitchen ticket not found for order: " + orderId));

        mockMvc.perform(get(
                        "/api/v1/kitchen/tickets/order/{orderId}",
                        orderId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void updateTicketStatus_shouldReturn200() throws Exception {

        KitchenTicketResponse updatedResponse =
                new KitchenTicketResponse(
                        ticketResponse.id(),
                        orderId,
                        restaurantId,
                        ticketResponse.sessionId(),
                        ticketResponse.tableId(),
                        ticketResponse.items(),
                        ticketResponse.subtotal(),
                        KitchenOrderStatus.IN_PREPARATION,
                        ticketResponse.createdAt(),
                        Instant.now()
                );

        when(kitchenTicketService.updateTicketStatus(
                orderId, KitchenOrderStatus.IN_PREPARATION))
                .thenReturn(updatedResponse);

        mockMvc.perform(patch(
                        "/api/v1/kitchen/tickets/order/{orderId}/status",
                        orderId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "status": "IN_PREPARATION"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PREPARATION"));

        verify(kitchenTicketService).updateTicketStatus(
                orderId, KitchenOrderStatus.IN_PREPARATION);
    }

    @Test
    void updateTicketStatus_whenTransitionInvalid_shouldReturn400()
            throws Exception {

        when(kitchenTicketService.updateTicketStatus(
                orderId, KitchenOrderStatus.IN_PREPARATION))
                .thenThrow(new IllegalArgumentException(
                        "Invalid kitchen status transition"));

        mockMvc.perform(patch(
                        "/api/v1/kitchen/tickets/order/{orderId}/status",
                        orderId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "status": "IN_PREPARATION"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void updateTicketStatus_whenTicketNotFound_shouldReturn404()
            throws Exception {

        when(kitchenTicketService.updateTicketStatus(
                orderId, KitchenOrderStatus.IN_PREPARATION))
                .thenThrow(new KitchenTicketNotFoundException(
                        "Kitchen ticket not found"));

        mockMvc.perform(patch(
                        "/api/v1/kitchen/tickets/order/{orderId}/status",
                        orderId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "status": "IN_PREPARATION"
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void updateTicketStatus_whenStatusMissing_shouldReturn400()
            throws Exception {

        mockMvc.perform(patch(
                        "/api/v1/kitchen/tickets/order/{orderId}/status",
                        orderId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(kitchenTicketService);
    }

    @Test
    void updateTicketStatus_whenStatusInvalid_shouldReturn400()
            throws Exception {

        mockMvc.perform(patch(
                        "/api/v1/kitchen/tickets/order/{orderId}/status",
                        orderId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "status": "PREPARING"
                                }
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(kitchenTicketService);
    }
}
