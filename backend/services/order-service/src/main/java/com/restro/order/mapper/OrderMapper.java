package com.restro.order.mapper;

import com.restro.order.dto.response.OrderItemResponse;
import com.restro.order.dto.response.OrderResponse;
import com.restro.order.entities.Order;
import com.restro.order.entities.OrderItem;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class OrderMapper {

    public OrderResponse toResponse(Order order) {
        List<OrderItemResponse> items = order.getItems().stream()
                .map(this::toItemResponse)
                .toList();

        return new OrderResponse(order.getId(), order.getRestaurantId(),
                order.getSessionId(), order.getTableId(), order.getStatus(),
                items, order.getSubtotal(), order.getCreatedAt(), order.getUpdatedAt());
    }

    private OrderItemResponse toItemResponse(OrderItem item) {
        return new OrderItemResponse(item.getId(), item.getMenuItemId(), item.getItemName(),
                item.getQuantity(), item.getUnitPrice(), item.getLineTotal(),
                item.getCreatedAt(), item.getUpdatedAt());
    }
}
