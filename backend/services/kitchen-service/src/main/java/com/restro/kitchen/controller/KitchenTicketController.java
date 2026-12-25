package com.restro.kitchen.controller;

import com.restro.kitchen.dto.response.KitchenTicketResponse;
import com.restro.kitchen.enums.KitchenOrderStatus;
import com.restro.kitchen.service.KitchenTicketService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/kitchen/tickets")
public class KitchenTicketController {

    private final KitchenTicketService kitchenTicketService;

    public KitchenTicketController(KitchenTicketService kitchenTicketService) {
        this.kitchenTicketService = kitchenTicketService;
    }

    @GetMapping("/restaurant/{restaurantId}")
    public List<KitchenTicketResponse> getTicketsByRestaurant(
            @PathVariable UUID restaurantId) {

        return kitchenTicketService.getTicketsByRestaurant(restaurantId);
    }

    @GetMapping("/restaurant/{restaurantId}/status/{status}")
    public List<KitchenTicketResponse> getTicketsByStatus(
            @PathVariable UUID restaurantId,
            @PathVariable KitchenOrderStatus status) {

        return kitchenTicketService.getTicketsByRestaurantAndStatus(
                restaurantId, status);
    }

    @GetMapping("/order/{orderId}")
    public KitchenTicketResponse getTicketByOrderId(
            @PathVariable UUID orderId) {

        return kitchenTicketService.getTicketByOrderId(orderId);
    }

    @PatchMapping("/order/{orderId}/status")
    public KitchenTicketResponse updateTicketStatus(
            @PathVariable UUID orderId,
            @Valid @RequestBody UpdateKitchenStatusRequest request) {

        return kitchenTicketService.updateTicketStatus(
                orderId, request.status());
    }

    public record UpdateKitchenStatusRequest(
            @NotNull KitchenOrderStatus status) {
    }
}