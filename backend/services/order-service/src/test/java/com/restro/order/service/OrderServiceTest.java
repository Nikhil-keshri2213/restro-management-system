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
import com.restro.order.enums.OrderStatus;
import com.restro.order.exception.InvalidOrderException;
import com.restro.order.exception.OrderNotFoundException;
import com.restro.order.mapper.OrderMapper;
import com.restro.order.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.web.client.ResourceAccessException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private SessionServiceClient sessionServiceClient;

    @Mock
    private MenuServiceClient menuServiceClient;

    @Mock
    private OrderMapper orderMapper;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    private OrderService orderService;

    private UUID restaurantId;
    private UUID sessionId;
    private UUID tableId;
    private UUID orderId;

    @BeforeEach
    void setUp() {
        restaurantId = UUID.randomUUID();
        sessionId = UUID.randomUUID();
        tableId = UUID.randomUUID();
        orderId = UUID.randomUUID();

        orderService = new OrderService(
                orderRepository,
                sessionServiceClient,
                menuServiceClient,
                orderMapper,
                eventPublisher
        );
    }

    @Test
    void createOrder_savesConfirmedOrderAndCalculatesTotals() {
        CreateOrderRequest request = request(2);

        when(sessionServiceClient.getSession(sessionId))
                .thenReturn(activeSession());

        when(menuServiceClient.getMenuItem("mongo-menu-id"))
                .thenReturn(menuItem("249.00", true));

        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        OrderResponse response = mock(OrderResponse.class);

        when(orderMapper.toResponse(any(Order.class)))
                .thenReturn(response);

        assertSame(response, orderService.createOrder(request));

        verify(orderRepository).save(argThat(order ->
                order.getStatus() == OrderStatus.CONFIRMED
                        && order.getItems().size() == 1
                        && order.getItems().get(0).getQuantity() == 2
                        && order.getSubtotal().compareTo(
                                new BigDecimal("498.00")) == 0
        ));

        verify(eventPublisher).publishEvent(
                any(OrderCreatedEvent.class));

        verify(sessionServiceClient).recordActivity(sessionId);
    }

    @Test
    void createOrder_rejectsInactiveSession() {
        when(sessionServiceClient.getSession(sessionId))
                .thenReturn(new SessionClientResponse(
                        sessionId,
                        tableId,
                        "COMPLETED",
                        Instant.now(),
                        Instant.now(),
                        false,
                        null
                ));

        assertThrows(
                InvalidOrderException.class,
                () -> orderService.createOrder(request(1))
        );

        verifyNoInteractions(menuServiceClient, orderRepository);
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void createOrder_rejectsTableMismatch() {
        when(sessionServiceClient.getSession(sessionId))
                .thenReturn(new SessionClientResponse(
                        sessionId,
                        UUID.randomUUID(),
                        "ACTIVE",
                        Instant.now(),
                        Instant.now(),
                        false,
                        null
                ));

        assertThrows(
                InvalidOrderException.class,
                () -> orderService.createOrder(request(1))
        );

        verifyNoInteractions(menuServiceClient, orderRepository);
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void createOrder_rejectsMenuItemFromAnotherRestaurant() {
        when(sessionServiceClient.getSession(sessionId))
                .thenReturn(activeSession());

        MenuItemClientResponse menu = new MenuItemClientResponse(
                "mongo-menu-id",
                UUID.randomUUID(),
                "Paneer",
                "",
                "MAIN_COURSE",
                new BigDecimal("100"),
                null,
                true,
                true,
                null,
                null
        );

        when(menuServiceClient.getMenuItem("mongo-menu-id"))
                .thenReturn(menu);

        assertThrows(
                InvalidOrderException.class,
                () -> orderService.createOrder(request(1))
        );

        verify(orderRepository, never()).save(any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void createOrder_rejectsUnavailableMenuItem() {
        when(sessionServiceClient.getSession(sessionId))
                .thenReturn(activeSession());

        when(menuServiceClient.getMenuItem("mongo-menu-id"))
                .thenReturn(menuItem("100", false));

        assertThrows(
                InvalidOrderException.class,
                () -> orderService.createOrder(request(1))
        );

        verify(orderRepository, never()).save(any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void createOrder_sessionServiceFailureDoesNotSaveOrder() {
        when(sessionServiceClient.getSession(sessionId))
                .thenThrow(new ResourceAccessException("offline"));

        assertThrows(
                RuntimeException.class,
                () -> orderService.createOrder(request(1))
        );

        verifyNoInteractions(menuServiceClient, orderRepository);
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void createOrder_activityFailureDoesNotLoseSavedOrder() {
        when(sessionServiceClient.getSession(sessionId))
                .thenReturn(activeSession());

        when(menuServiceClient.getMenuItem("mongo-menu-id"))
                .thenReturn(menuItem("100", true));

        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        doThrow(new ResourceAccessException("session service offline"))
                .when(sessionServiceClient)
                .recordActivity(sessionId);

        when(orderMapper.toResponse(any(Order.class)))
                .thenReturn(mock(OrderResponse.class));

        assertDoesNotThrow(
                () -> orderService.createOrder(request(1))
        );

        verify(orderRepository).save(any(Order.class));

        verify(eventPublisher).publishEvent(
                any(OrderCreatedEvent.class));
    }

    @Test
    void updateOrderStatus_allowsValidProgression() {
        Order order = order(OrderStatus.CONFIRMED);

        when(orderRepository.findById(orderId))
                .thenReturn(Optional.of(order));

        when(orderMapper.toResponse(order))
                .thenReturn(mock(OrderResponse.class));

        orderService.updateOrderStatus(
                orderId,
                OrderStatus.IN_PREPARATION
        );

        assertEquals(
                OrderStatus.IN_PREPARATION,
                order.getStatus()
        );
    }

    @Test
    void updateOrderStatus_rejectsSkippingWorkflowStep() {
        when(orderRepository.findById(orderId))
                .thenReturn(Optional.of(order(OrderStatus.CONFIRMED)));

        assertThrows(
                InvalidOrderException.class,
                () -> orderService.updateOrderStatus(
                        orderId,
                        OrderStatus.READY
                )
        );
    }

    @Test
    void updateOrderStatus_rejectsChangesToTerminalOrder() {
        when(orderRepository.findById(orderId))
                .thenReturn(Optional.of(order(OrderStatus.COMPLETED)));

        assertThrows(
                InvalidOrderException.class,
                () -> orderService.updateOrderStatus(
                        orderId,
                        OrderStatus.CANCELLED
                )
        );
    }

    @Test
    void updateOrderStatus_rejectsUnknownOrder() {
        when(orderRepository.findById(orderId))
                .thenReturn(Optional.empty());

        assertThrows(
                OrderNotFoundException.class,
                () -> orderService.updateOrderStatus(
                        orderId,
                        OrderStatus.IN_PREPARATION
                )
        );
    }

    @Test
    void getOrder_returnsMappedOrder() {
        Order order = order(OrderStatus.READY);
        OrderResponse response = mock(OrderResponse.class);

        when(orderRepository.findById(orderId))
                .thenReturn(Optional.of(order));

        when(orderMapper.toResponse(order))
                .thenReturn(response);

        assertSame(response, orderService.getOrder(orderId));
    }

    @Test
    void getOrder_rejectsUnknownOrder() {
        when(orderRepository.findById(orderId))
                .thenReturn(Optional.empty());

        assertThrows(
                OrderNotFoundException.class,
                () -> orderService.getOrder(orderId)
        );
    }

    private CreateOrderRequest request(int quantity) {
        OrderItemRequest item = new OrderItemRequest();
        item.setMenuItemId("mongo-menu-id");
        item.setQuantity(quantity);

        CreateOrderRequest request = new CreateOrderRequest();
        request.setRestaurantId(restaurantId);
        request.setSessionId(sessionId);
        request.setTableId(tableId);
        request.setItems(List.of(item));

        return request;
    }

    private SessionClientResponse activeSession() {
        return new SessionClientResponse(
                sessionId,
                tableId,
                "ACTIVE",
                Instant.now(),
                Instant.now(),
                false,
                null
        );
    }

    private MenuItemClientResponse menuItem(
            String price,
            boolean available) {

        return new MenuItemClientResponse(
                "mongo-menu-id",
                restaurantId,
                "Paneer Butter Masala",
                "",
                "MAIN_COURSE",
                new BigDecimal(price),
                null,
                true,
                available,
                null,
                null
        );
    }

    private Order order(OrderStatus status) {
        Order order = new Order();
        order.setId(orderId);
        order.setStatus(status);
        return order;
    }
}