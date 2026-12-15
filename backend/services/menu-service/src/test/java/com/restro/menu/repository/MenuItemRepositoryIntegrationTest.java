
package com.restro.menu.repository;

import com.restro.menu.document.MenuItem;
import com.restro.menu.dto.request.CreateMenuItemRequest;
import com.restro.menu.dto.request.UpdateMenuItemRequest;
import com.restro.menu.dto.response.MenuItemResponse;
import com.restro.menu.enums.MenuCategory;
import com.restro.menu.exception.DuplicateMenuItemException;
import com.restro.menu.exception.MenuItemNotFoundException;
import com.restro.menu.service.MenuService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Testcontainers
@ActiveProfiles("test")
class MenuItemRepositoryIntegrationTest {

    @Container
    static final MongoDBContainer mongoDBContainer =
            new MongoDBContainer("mongo:7.0");

    @DynamicPropertySource
    static void configureMongoDB(DynamicPropertyRegistry registry) {
        registry.add(
                "spring.data.mongodb.uri",
                mongoDBContainer::getReplicaSetUrl
        );
    }

    @Autowired
    private MenuService menuService;

    @Autowired
    private MenuItemRepository menuItemRepository;

    private UUID restaurantId;

    @BeforeEach
    void setUp() {
        menuItemRepository.deleteAll();
        restaurantId = UUID.randomUUID();
    }

    private CreateMenuItemRequest createRequest(
            String name,
            MenuCategory category,
            boolean available
    ) {
        return new CreateMenuItemRequest(
                restaurantId,
                name,
                "Test menu description",
                category,
                new BigDecimal("250.00"),
                "image.png",
                true,
                available
        );
    }

    @Test
    void createMenuItem_shouldPersistInMongoDB() {
        MenuItemResponse response = menuService.createMenuItem(
                createRequest("Paneer Tikka", MenuCategory.STARTERS, true)
        );

        assertNotNull(response.id());

        MenuItem savedItem = menuItemRepository
                .findById(response.id())
                .orElseThrow();

        assertEquals("Paneer Tikka", savedItem.getName());
        assertEquals(restaurantId, savedItem.getRestaurantId());
        assertEquals(new BigDecimal("250.00"), savedItem.getPrice());
    }

    @Test
    void getMenuItemById_shouldReturnPersistedItem() {
        MenuItemResponse created = menuService.createMenuItem(
                createRequest("Paneer Tikka", MenuCategory.STARTERS, true)
        );

        MenuItemResponse response =
                menuService.getMenuItemById(created.id());

        assertEquals(created.id(), response.id());
        assertEquals("Paneer Tikka", response.name());
    }

    @Test
    void getMenuByRestaurant_shouldReturnRestaurantItems() {
        menuService.createMenuItem(
                createRequest("Paneer Tikka", MenuCategory.STARTERS, true)
        );

        menuService.createMenuItem(
                createRequest("Veg Biryani", MenuCategory.RICE, true)
        );

        List<MenuItemResponse> menu =
                menuService.getMenuByRestaurant(restaurantId);

        assertEquals(2, menu.size());
    }

    @Test
    void getAvailableMenu_shouldReturnOnlyAvailableItems() {
        menuService.createMenuItem(
                createRequest("Paneer Tikka", MenuCategory.STARTERS, true)
        );

        menuService.createMenuItem(
                createRequest("Veg Biryani", MenuCategory.RICE, false)
        );

        List<MenuItemResponse> availableMenu =
                menuService.getAvailableMenu(restaurantId);

        assertEquals(1, availableMenu.size());
        assertEquals("Paneer Tikka", availableMenu.get(0).name());
    }

    @Test
    void getMenuByCategory_shouldReturnMatchingAvailableItems() {
        menuService.createMenuItem(
                createRequest("Paneer Tikka", MenuCategory.STARTERS, true)
        );

        menuService.createMenuItem(
                createRequest("Veg Biryani", MenuCategory.RICE, true)
        );

        menuService.createMenuItem(
                createRequest("Chicken Tikka", MenuCategory.STARTERS, false)
        );

        List<MenuItemResponse> starters =
                menuService.getMenuByCategory(
                        restaurantId,
                        MenuCategory.STARTERS
                );

        assertEquals(1, starters.size());
        assertEquals("Paneer Tikka", starters.get(0).name());
    }

    @Test
    void updateMenuItem_shouldPersistChanges() {
        MenuItemResponse created = menuService.createMenuItem(
                createRequest("Paneer Tikka", MenuCategory.STARTERS, true)
        );

        UpdateMenuItemRequest updateRequest =
                new UpdateMenuItemRequest(
                        "Paneer Tikka Premium",
                        "Updated description",
                        MenuCategory.STARTERS,
                        new BigDecimal("350.00"),
                        "updated-image.png",
                        true,
                        false
                );

        MenuItemResponse updated =
                menuService.updateMenuItem(created.id(), updateRequest);

        assertEquals("Paneer Tikka Premium", updated.name());
        assertEquals(new BigDecimal("350.00"), updated.price());
        assertFalse(updated.available());

        MenuItem savedItem =
                menuItemRepository.findById(created.id()).orElseThrow();

        assertEquals("Paneer Tikka Premium", savedItem.getName());
        assertEquals(new BigDecimal("350.00"), savedItem.getPrice());
        assertFalse(savedItem.getAvailable());
    }

    @Test
    void deleteMenuItem_shouldRemoveFromMongoDB() {
        MenuItemResponse created = menuService.createMenuItem(
                createRequest("Paneer Tikka", MenuCategory.STARTERS, true)
        );

        menuService.deleteMenuItem(created.id());

        assertTrue(menuItemRepository.findById(created.id()).isEmpty());
    }

    @Test
    void createMenuItem_shouldRejectDuplicateName() {
        menuService.createMenuItem(
                createRequest("Paneer Tikka", MenuCategory.STARTERS, true)
        );

        assertThrows(
                DuplicateMenuItemException.class,
                () -> menuService.createMenuItem(
                        createRequest(
                                "Paneer Tikka",
                                MenuCategory.STARTERS,
                                true
                        )
                )
        );
    }

    @Test
    void getMenuItemById_shouldThrowWhenItemDoesNotExist() {
        assertThrows(
                MenuItemNotFoundException.class,
                () -> menuService.getMenuItemById("unknown-item")
        );
    }
}
