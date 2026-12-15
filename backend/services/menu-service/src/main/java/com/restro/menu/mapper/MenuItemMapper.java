
package com.restro.menu.mapper;

import com.restro.menu.document.MenuItem;
import com.restro.menu.dto.request.CreateMenuItemRequest;
import com.restro.menu.dto.request.UpdateMenuItemRequest;
import com.restro.menu.dto.response.MenuItemResponse;
import org.springframework.stereotype.Component;

@Component
public class MenuItemMapper {

    public MenuItem toDocument(CreateMenuItemRequest request) {
        return MenuItem.builder()
                .restaurantId(request.restaurantId())
                .name(request.name())
                .description(request.description())
                .category(request.category())
                .price(request.price())
                .imageUrl(request.imageUrl())
                .vegetarian(request.vegetarian())
                .available(request.available())
                .build();
    }

    public void updateDocument(MenuItem item, UpdateMenuItemRequest request) {
        item.setName(request.name());
        item.setDescription(request.description());
        item.setCategory(request.category());
        item.setPrice(request.price());
        item.setImageUrl(request.imageUrl());
        item.setVegetarian(request.vegetarian());
        item.setAvailable(request.available());
    }

    public MenuItemResponse toResponse(MenuItem item) {
        return new MenuItemResponse(
                item.getId(),
                item.getRestaurantId(),
                item.getName(),
                item.getDescription(),
                item.getCategory(),
                item.getPrice(),
                item.getImageUrl(),
                item.getVegetarian(),
                item.getAvailable(),
                item.getCreatedAt(),
                item.getUpdatedAt()
        );
    }
}
