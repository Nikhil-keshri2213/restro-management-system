
package com.restro.menu.service;

import com.restro.menu.document.MenuItem;
import com.restro.menu.dto.request.CreateMenuItemRequest;
import com.restro.menu.dto.request.UpdateMenuItemRequest;
import com.restro.menu.dto.response.MenuItemResponse;
import com.restro.menu.enums.MenuCategory;
import com.restro.menu.exception.DuplicateMenuItemException;
import com.restro.menu.exception.MenuItemNotFoundException;
import com.restro.menu.mapper.MenuItemMapper;
import com.restro.menu.repository.MenuItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MenuService {

    private final MenuItemRepository menuItemRepository;
    private final MenuItemMapper menuItemMapper;

    public MenuItemResponse createMenuItem(CreateMenuItemRequest request) {

        boolean duplicateExists =
                menuItemRepository.existsByRestaurantIdAndNameIgnoreCase(
                        request.restaurantId(),
                        request.name()
                );

        if (duplicateExists) {
            throw new DuplicateMenuItemException(
                    "Menu item already exists with name: " + request.name()
            );
        }

        MenuItem menuItem = menuItemMapper.toDocument(request);
        MenuItem savedItem = menuItemRepository.save(menuItem);

        return menuItemMapper.toResponse(savedItem);
    }

    public List<MenuItemResponse> getMenuByRestaurant(UUID restaurantId) {
        return menuItemRepository.findByRestaurantId(restaurantId)
                .stream()
                .map(menuItemMapper::toResponse)
                .toList();
    }

    public List<MenuItemResponse> getAvailableMenu(UUID restaurantId) {
        return menuItemRepository.findByRestaurantIdAndAvailableTrue(restaurantId)
                .stream()
                .map(menuItemMapper::toResponse)
                .toList();
    }

    public List<MenuItemResponse> getMenuByCategory(
            UUID restaurantId,
            MenuCategory category
    ) {
        return menuItemRepository
                .findByRestaurantIdAndCategoryAndAvailableTrue(restaurantId, category)
                .stream()
                .map(menuItemMapper::toResponse)
                .toList();
    }

    public MenuItemResponse getMenuItemById(String itemId) {
        MenuItem menuItem = findMenuItemOrThrow(itemId);

        return menuItemMapper.toResponse(menuItem);
    }

    public MenuItemResponse updateMenuItem(
            String itemId,
            UpdateMenuItemRequest request
    ) {
        MenuItem menuItem = findMenuItemOrThrow(itemId);

        boolean nameChanged =
                !menuItem.getName().equalsIgnoreCase(request.name());

        if (nameChanged) {
            boolean duplicateExists =
                    menuItemRepository.existsByRestaurantIdAndNameIgnoreCase(
                            menuItem.getRestaurantId(),
                            request.name()
                    );

            if (duplicateExists) {
                throw new DuplicateMenuItemException(
                        "Menu item already exists with name: " + request.name()
                );
            }
        }

        menuItemMapper.updateDocument(menuItem, request);

        MenuItem updatedItem = menuItemRepository.save(menuItem);

        return menuItemMapper.toResponse(updatedItem);
    }

    public void deleteMenuItem(String itemId) {
        MenuItem menuItem = findMenuItemOrThrow(itemId);
        menuItemRepository.delete(menuItem);
    }

    private MenuItem findMenuItemOrThrow(String itemId) {
        return menuItemRepository.findById(itemId)
                .orElseThrow(() -> new MenuItemNotFoundException(
                        "Menu item not found with ID: " + itemId
                ));
    }
}
