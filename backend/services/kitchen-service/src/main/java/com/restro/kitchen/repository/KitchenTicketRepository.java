package com.restro.kitchen.repository;

import com.restro.kitchen.entities.KitchenTicket;
import com.restro.kitchen.enums.KitchenOrderStatus;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface KitchenTicketRepository
        extends MongoRepository<KitchenTicket, String> {

    Optional<KitchenTicket> findByOrderId(UUID orderId);

    boolean existsByOrderId(UUID orderId);

    List<KitchenTicket> findByRestaurantIdOrderByCreatedAtDesc(
            UUID restaurantId
    );

    List<KitchenTicket> findByRestaurantIdAndStatusOrderByCreatedAtAsc(
            UUID restaurantId,
            KitchenOrderStatus status
    );
}