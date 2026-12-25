package com.restro.order.service;

import com.restro.events.order.OrderCreatedEvent;
import com.restro.order.client.MenuServiceClient;
import com.restro.order.client.SessionServiceClient;
import com.restro.order.dto.client.MenuItemClientResponse;
import com.restro.order.dto.client.SessionClientResponse;
import com.restro.order.dto.request.CreateOrderRequest;
import com.restro.order.dto.request.OrderItemRequest;
import com.restro.order.dto.response.OrderResponse;
import com.restro.order.entities.Order;
import com.restro.order.entities.OrderItem;
import com.restro.order.enums.OrderStatus;
import com.restro.order.exception.ExternalServiceException;
import com.restro.order.exception.InvalidOrderException;
import com.restro.order.exception.OrderNotFoundException;
import com.restro.order.mapper.OrderMapper;
import com.restro.order.repository.OrderRepository;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final SessionServiceClient sessionServiceClient;
    private final MenuServiceClient menuServiceClient;
    private final OrderMapper orderMapper;
    private final ApplicationEventPublisher eventPublisher;

    public OrderService(OrderRepository orderRepository,
            SessionServiceClient sessionServiceClient,
            MenuServiceClient menuServiceClient,
            OrderMapper orderMapper,
            ApplicationEventPublisher eventPublisher) {
        this.orderRepository = orderRepository;
        this.sessionServiceClient = sessionServiceClient;
        this.menuServiceClient = menuServiceClient;
        this.orderMapper = orderMapper;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request) {
        SessionClientResponse session;
        try {
            session = sessionServiceClient.getSession(request.getSessionId());
        } catch (RestClientException ex) {
            throw new ExternalServiceException("Unable to validate dining session", ex);
        }

        if (session == null) {
            throw new ExternalServiceException("Session Service returned an empty response");
        }
        if (!"ACTIVE".equals(session.status())) {
            throw new InvalidOrderException("Orders can only be placed in an active dining session");
        }
        if (!request.getTableId().equals(session.tableId())) {
            throw new InvalidOrderException("The requested table does not belong to this session");
        }

        Order order = new Order();
        order.setRestaurantId(request.getRestaurantId());
        order.setSessionId(request.getSessionId());
        order.setTableId(request.getTableId());
        order.setStatus(OrderStatus.CONFIRMED);

        BigDecimal subtotal = BigDecimal.ZERO;
        for (OrderItemRequest requestedItem : request.getItems()) {
            MenuItemClientResponse menuItem;
            try {
                menuItem = menuServiceClient.getMenuItem(requestedItem.getMenuItemId());
            } catch (RestClientException ex) {
                throw new ExternalServiceException(
                        "Unable to validate menu item: " + requestedItem.getMenuItemId(), ex);
            }

            if (menuItem == null) {
                throw new ExternalServiceException("Menu Service returned an empty response");
            }
            if (!request.getRestaurantId().equals(menuItem.restaurantId())) {
                throw new InvalidOrderException("Menu item belongs to a different restaurant: " + menuItem.id());
            }
            if (!Boolean.TRUE.equals(menuItem.available())) {
                throw new InvalidOrderException("Menu item is unavailable: " + menuItem.name());
            }
            if (menuItem.price() == null || menuItem.price().compareTo(BigDecimal.ZERO) <= 0) {
                throw new InvalidOrderException("Menu item has an invalid price: " + menuItem.name());
            }

            BigDecimal lineTotal = menuItem.price().multiply(BigDecimal.valueOf(requestedItem.getQuantity()));
            OrderItem item = new OrderItem();
            item.setMenuItemId(menuItem.id());
            item.setItemName(menuItem.name());
            item.setQuantity(requestedItem.getQuantity());
            item.setUnitPrice(menuItem.price());
            item.setLineTotal(lineTotal);
            order.addItem(item);
            subtotal = subtotal.add(lineTotal);
        }

        order.setSubtotal(subtotal);
        Order savedOrder = orderRepository.save(order);

        OrderCreatedEvent event = new OrderCreatedEvent(
                UUID.randomUUID(),
                savedOrder.getId(),
                savedOrder.getRestaurantId(),
                savedOrder.getSessionId(),
                savedOrder.getTableId(),
                savedOrder.getItems().stream()
                        .map(item -> new OrderCreatedEvent.OrderItem(
                                item.getMenuItemId(),
                                item.getItemName(),
                                item.getQuantity(),
                                item.getUnitPrice(),
                                item.getLineTotal()))
                        .toList(),
                savedOrder.getSubtotal(),
                savedOrder.getCreatedAt());

        eventPublisher.publishEvent(event);

        // Activity update is best-effort: it must not turn a successfully saved order
        // into a failed request.
        try {
            sessionServiceClient.recordActivity(request.getSessionId());
        } catch (RestClientException ignored) {
            // The order is already persisted. Session activity can be refreshed by
            // subsequent guest activity.
        }

        return orderMapper.toResponse(savedOrder);
    }

    @Transactional
    public OrderResponse updateOrderStatus(UUID orderId, OrderStatus newStatus) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order not found: " + orderId));

        if (!order.getStatus().canTransitionTo(newStatus)) {
            throw new InvalidOrderException("Invalid order status transition: "
                    + order.getStatus() + " -> " + newStatus);
        }
        order.setStatus(newStatus);
        return orderMapper.toResponse(order);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(UUID orderId) {
        return orderRepository.findById(orderId)
                .map(orderMapper::toResponse)
                .orElseThrow(() -> new OrderNotFoundException("Order not found: " + orderId));
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getOrdersBySession(UUID sessionId) {
        return orderRepository.findBySessionIdOrderByCreatedAtDesc(sessionId)
                .stream().map(orderMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getOrdersByRestaurant(UUID restaurantId) {
        return orderRepository.findByRestaurantIdOrderByCreatedAtDesc(restaurantId)
                .stream().map(orderMapper::toResponse).toList();
    }
}
