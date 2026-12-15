
package com.restro.menu.repository;

import com.restro.menu.document.MenuItem;
import com.restro.menu.enums.MenuCategory;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.UUID;

public interface MenuItemRepository extends MongoRepository<MenuItem, String> {

    List<MenuItem> findByRestaurantId(UUID restaurantId);

    List<MenuItem> findByRestaurantIdAndAvailableTrue(UUID restaurantId);

    List<MenuItem> findByRestaurantIdAndCategory(
            UUID restaurantId,
            MenuCategory category
    );

    List<MenuItem> findByRestaurantIdAndCategoryAndAvailableTrue(
            UUID restaurantId,
            MenuCategory category
    );

    boolean existsByRestaurantIdAndNameIgnoreCase(
            UUID restaurantId,
            String name
    );
}
