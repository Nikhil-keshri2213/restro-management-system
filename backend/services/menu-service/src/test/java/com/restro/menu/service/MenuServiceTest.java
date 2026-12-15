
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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MenuServiceTest {

    @Mock
    private MenuItemRepository menuItemRepository;

    @Mock
    private MenuItemMapper menuItemMapper;

    @InjectMocks
    private MenuService menuService;

    private final UUID restaurantId = UUID.randomUUID();

    private MenuItem createItem() {
        return MenuItem.builder()
                .id("item-101")
                .restaurantId(restaurantId)
                .name("Paneer Tikka")
                .description("Spicy grilled paneer")
                .category(MenuCategory.STARTERS)
                .price(new BigDecimal("250.00"))
                .imageUrl("image.png")
                .vegetarian(true)
                .available(true)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
    }

    private MenuItemResponse createResponse() {
        MenuItem item = createItem();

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

    @Test
    void createMenuItem_shouldSaveAndReturnResponse() {
        CreateMenuItemRequest request = mock(CreateMenuItemRequest.class);
        MenuItem item = createItem();
        MenuItemResponse response = createResponse();

        when(request.restaurantId()).thenReturn(restaurantId);
        when(request.name()).thenReturn("Paneer Tikka");
        when(menuItemRepository.existsByRestaurantIdAndNameIgnoreCase(
                restaurantId, "Paneer Tikka")).thenReturn(false);
        when(menuItemMapper.toDocument(request)).thenReturn(item);
        when(menuItemRepository.save(item)).thenReturn(item);
        when(menuItemMapper.toResponse(item)).thenReturn(response);

        MenuItemResponse result = menuService.createMenuItem(request);

        assertEquals(response, result);
        verify(menuItemRepository).save(item);
    }

    @Test
    void createMenuItem_shouldThrowWhenDuplicateExists() {
        CreateMenuItemRequest request = mock(CreateMenuItemRequest.class);

        when(request.restaurantId()).thenReturn(restaurantId);
        when(request.name()).thenReturn("Paneer Tikka");
        when(menuItemRepository.existsByRestaurantIdAndNameIgnoreCase(
                restaurantId, "Paneer Tikka")).thenReturn(true);

        assertThrows(DuplicateMenuItemException.class,
                () -> menuService.createMenuItem(request));

        verify(menuItemRepository, never()).save(any());
    }

    @Test
    void getMenuByRestaurant_shouldReturnMappedItems() {
        MenuItem item = createItem();
        MenuItemResponse response = createResponse();

        when(menuItemRepository.findByRestaurantId(restaurantId))
                .thenReturn(List.of(item));
        when(menuItemMapper.toResponse(item)).thenReturn(response);

        List<MenuItemResponse> result =
                menuService.getMenuByRestaurant(restaurantId);

        assertEquals(1, result.size());
        assertEquals(response, result.get(0));
    }

    @Test
    void getAvailableMenu_shouldReturnAvailableItems() {
        MenuItem item = createItem();
        MenuItemResponse response = createResponse();

        when(menuItemRepository.findByRestaurantIdAndAvailableTrue(restaurantId))
                .thenReturn(List.of(item));
        when(menuItemMapper.toResponse(item)).thenReturn(response);

        List<MenuItemResponse> result =
                menuService.getAvailableMenu(restaurantId);

        assertEquals(List.of(response), result);
    }

    @Test
    void getMenuByCategory_shouldReturnMappedItems() {
        MenuItem item = createItem();
        MenuItemResponse response = createResponse();

        when(menuItemRepository
                .findByRestaurantIdAndCategoryAndAvailableTrue(
                        restaurantId, MenuCategory.STARTERS))
                .thenReturn(List.of(item));
        when(menuItemMapper.toResponse(item)).thenReturn(response);

        List<MenuItemResponse> result =
                menuService.getMenuByCategory(
                        restaurantId, MenuCategory.STARTERS);

        assertEquals(List.of(response), result);
    }

    @Test
    void getMenuItemById_shouldReturnItem() {
        MenuItem item = createItem();
        MenuItemResponse response = createResponse();

        when(menuItemRepository.findById("item-101"))
                .thenReturn(Optional.of(item));
        when(menuItemMapper.toResponse(item)).thenReturn(response);

        MenuItemResponse result =
                menuService.getMenuItemById("item-101");

        assertEquals(response, result);
    }

    @Test
    void getMenuItemById_shouldThrowWhenNotFound() {
        when(menuItemRepository.findById("unknown"))
                .thenReturn(Optional.empty());

        assertThrows(MenuItemNotFoundException.class,
                () -> menuService.getMenuItemById("unknown"));
    }

    @Test
    void updateMenuItem_shouldUpdateAndReturnResponse() {
        MenuItem item = createItem();
        UpdateMenuItemRequest request = mock(UpdateMenuItemRequest.class);
        MenuItemResponse response = createResponse();

        when(request.name()).thenReturn("Paneer Tikka");
        when(menuItemRepository.findById("item-101"))
                .thenReturn(Optional.of(item));
        when(menuItemRepository.existsByRestaurantIdAndNameIgnoreCase(
                restaurantId, "Paneer Tikka")).thenReturn(false);
        when(menuItemRepository.save(item)).thenReturn(item);
        when(menuItemMapper.toResponse(item)).thenReturn(response);

        MenuItemResponse result =
                menuService.updateMenuItem("item-101", request);

        assertEquals(response, result);
        verify(menuItemMapper).updateDocument(item, request);
        verify(menuItemRepository).save(item);
    }

    @Test
    void updateMenuItem_shouldThrowWhenDuplicateNameExists() {
        MenuItem item = createItem();
        UpdateMenuItemRequest request = mock(UpdateMenuItemRequest.class);

        when(request.name()).thenReturn("Butter Paneer");
        when(menuItemRepository.findById("item-101"))
                .thenReturn(Optional.of(item));
        when(menuItemRepository.existsByRestaurantIdAndNameIgnoreCase(
                restaurantId, "Butter Paneer")).thenReturn(true);

        assertThrows(DuplicateMenuItemException.class,
                () -> menuService.updateMenuItem("item-101", request));

        verify(menuItemRepository, never()).save(any());
    }

    @Test
    void deleteMenuItem_shouldDeleteItem() {
        MenuItem item = createItem();

        when(menuItemRepository.findById("item-101"))
                .thenReturn(Optional.of(item));

        menuService.deleteMenuItem("item-101");

        verify(menuItemRepository).delete(item);
    }

    @Test
    void deleteMenuItem_shouldThrowWhenNotFound() {
        when(menuItemRepository.findById("unknown"))
                .thenReturn(Optional.empty());

        assertThrows(MenuItemNotFoundException.class,
                () -> menuService.deleteMenuItem("unknown"));

        verify(menuItemRepository, never()).delete(any());
    }
}
