package com.restro.order.controller;

import com.restro.order.dto.request.CreateOrderRequest;
import com.restro.order.dto.response.OrderResponse;
import com.restro.order.enums.OrderStatus;
import com.restro.order.service.OrderService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@Validated
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse createOrder(@Valid @RequestBody CreateOrderRequest request) {
        return orderService.createOrder(request);
    }

    @GetMapping("/{orderId}")
    public OrderResponse getOrder(@PathVariable UUID orderId) {
        return orderService.getOrder(orderId);
    }

    @GetMapping("/session/{sessionId}")
    public List<OrderResponse> getOrdersBySession(@PathVariable UUID sessionId) {
        return orderService.getOrdersBySession(sessionId);
    }

    @GetMapping("/restaurant/{restaurantId}")
    public List<OrderResponse> getOrdersByRestaurant(@PathVariable UUID restaurantId) {
        return orderService.getOrdersByRestaurant(restaurantId);
    }

    @PatchMapping("/{orderId}/status")
    public OrderResponse updateOrderStatus(@PathVariable UUID orderId,
                                           @Valid @RequestBody UpdateOrderStatusRequest request) {
        return orderService.updateOrderStatus(orderId, request.status());
    }

    public record UpdateOrderStatusRequest(@NotNull OrderStatus status) {}
}