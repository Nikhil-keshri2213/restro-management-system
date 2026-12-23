package com.restro.order.repository;

import com.restro.order.entities.Order;
import com.restro.order.enums.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrderRepository extends JpaRepository<Order, UUID> {
    List<Order> findBySessionIdOrderByCreatedAtDesc(UUID sessionId);
    List<Order> findByRestaurantIdOrderByCreatedAtDesc(UUID restaurantId);
    List<Order> findByRestaurantIdAndStatusOrderByCreatedAtDesc(UUID restaurantId, OrderStatus status);
    Optional<Order> findByIdAndRestaurantId(UUID orderId, UUID restaurantId);
    boolean existsByIdAndSessionId(UUID orderId, UUID sessionId);
}
