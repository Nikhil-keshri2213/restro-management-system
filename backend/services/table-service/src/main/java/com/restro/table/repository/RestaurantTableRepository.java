package com.restro.table.repository;

import com.restro.table.entities.RestaurantTable;
import com.restro.table.enums.TableStatus;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface RestaurantTableRepository extends JpaRepository<RestaurantTable, UUID> {

    List<RestaurantTable> findByRestaurantId(UUID restaurantId);
    List<RestaurantTable> findByRestaurantIdAndStatus(UUID restaurantId, TableStatus status);
    boolean existsByRestaurantIdAndTableNumber(UUID restaurantId, String tableNumber);
}