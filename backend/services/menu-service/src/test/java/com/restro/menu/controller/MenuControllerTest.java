
package com.restro.menu.controller;

import com.restro.menu.dto.request.CreateMenuItemRequest;
import com.restro.menu.dto.request.UpdateMenuItemRequest;
import com.restro.menu.dto.response.MenuItemResponse;
import com.restro.menu.enums.MenuCategory;
import com.restro.menu.exception.DuplicateMenuItemException;
import com.restro.menu.exception.GlobalExceptionHandler;
import com.restro.menu.exception.MenuItemNotFoundException;
import com.restro.menu.service.MenuService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(MenuController.class)
@Import(GlobalExceptionHandler.class)
class MenuControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MenuService menuService;

    private final UUID restaurantId =
            UUID.fromString("11111111-1111-1111-1111-111111111111");

    private MenuItemResponse createResponse() {
        return new MenuItemResponse(
                "item-101",
                restaurantId,
                "Paneer Tikka",
                "Spicy grilled paneer",
                MenuCategory.STARTERS,
                new BigDecimal("250.00"),
                "image.png",
                true,
                true,
                Instant.parse("2026-12-15T10:00:00Z"),
                Instant.parse("2026-12-15T10:00:00Z")
        );
    }

    private String validCreateRequest() {
        return """
                {
                    "restaurantId": "11111111-1111-1111-1111-111111111111",
                    "name": "Paneer Tikka",
                    "description": "Spicy grilled paneer",
                    "category": "STARTERS",
                    "price": 250.00,
                    "imageUrl": "image.png",
                    "vegetarian": true,
                    "available": true
                }
                """;
    }

    private String validUpdateRequest() {
        return """
                {
                    "name": "Paneer Tikka",
                    "description": "Updated paneer description",
                    "category": "STARTERS",
                    "price": 275.00,
                    "imageUrl": "image.png",
                    "vegetarian": true,
                    "available": true
                }
                """;
    }

    @Test
    void createMenuItem_shouldReturn201() throws Exception {
        when(menuService.createMenuItem(any(CreateMenuItemRequest.class)))
                .thenReturn(createResponse());

        mockMvc.perform(post("/api/v1/menu/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateRequest()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("item-101"))
                .andExpect(jsonPath("$.name").value("Paneer Tikka"))
                .andExpect(jsonPath("$.price").value(250.00))
                .andExpect(jsonPath("$.category").value("STARTERS"))
                .andExpect(jsonPath("$.available").value(true));
    }

    @Test
    void createMenuItem_shouldReturn400ForInvalidRequest() throws Exception {
        String invalidRequest = """
                {
                    "restaurantId": "11111111-1111-1111-1111-111111111111",
                    "name": "",
                    "category": "STARTERS",
                    "price": 0,
                    "vegetarian": true,
                    "available": true
                }
                """;

        mockMvc.perform(post("/api/v1/menu/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidRequest))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.path").value("/api/v1/menu/items"));

        verifyNoInteractions(menuService);
    }

    @Test
    void createMenuItem_shouldReturn409ForDuplicate() throws Exception {
        when(menuService.createMenuItem(any(CreateMenuItemRequest.class)))
                .thenThrow(new DuplicateMenuItemException(
                        "Menu item already exists with name: Paneer Tikka"));

        mockMvc.perform(post("/api/v1/menu/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateRequest()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message")
                        .value("Menu item already exists with name: Paneer Tikka"));
    }

    @Test
    void getMenuByRestaurant_shouldReturn200() throws Exception {
        when(menuService.getMenuByRestaurant(restaurantId))
                .thenReturn(List.of(createResponse()));

        mockMvc.perform(get("/api/v1/menu/restaurant/{restaurantId}",
                        restaurantId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("item-101"))
                .andExpect(jsonPath("$[0].name").value("Paneer Tikka"));
    }

    @Test
    void getAvailableMenu_shouldReturn200() throws Exception {
        when(menuService.getAvailableMenu(restaurantId))
                .thenReturn(List.of(createResponse()));

        mockMvc.perform(get(
                        "/api/v1/menu/restaurant/{restaurantId}/available",
                        restaurantId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].available").value(true));
    }

    @Test
    void getMenuByCategory_shouldReturn200() throws Exception {
        when(menuService.getMenuByCategory(
                restaurantId, MenuCategory.STARTERS))
                .thenReturn(List.of(createResponse()));

        mockMvc.perform(get(
                        "/api/v1/menu/restaurant/{restaurantId}/category/{category}",
                        restaurantId, "STARTERS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].category").value("STARTERS"));
    }

    @Test
    void getMenuByCategory_shouldReturn400ForInvalidCategory()
            throws Exception {
        mockMvc.perform(get(
                        "/api/v1/menu/restaurant/{restaurantId}/category/{category}",
                        restaurantId, "INVALID_CATEGORY"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"));

        verifyNoInteractions(menuService);
    }

    @Test
    void getMenuItemById_shouldReturn200() throws Exception {
        when(menuService.getMenuItemById("item-101"))
                .thenReturn(createResponse());

        mockMvc.perform(get("/api/v1/menu/items/{itemId}", "item-101"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("item-101"))
                .andExpect(jsonPath("$.name").value("Paneer Tikka"));
    }

    @Test
    void getMenuItemById_shouldReturn404WhenNotFound() throws Exception {
        when(menuService.getMenuItemById("unknown"))
                .thenThrow(new MenuItemNotFoundException(
                        "Menu item not found with ID: unknown"));

        mockMvc.perform(get("/api/v1/menu/items/{itemId}", "unknown"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message")
                        .value("Menu item not found with ID: unknown"));
    }

    @Test
    void updateMenuItem_shouldReturn200() throws Exception {
        when(menuService.updateMenuItem(
                eq("item-101"), any(UpdateMenuItemRequest.class)))
                .thenReturn(createResponse());

        mockMvc.perform(put("/api/v1/menu/items/{itemId}", "item-101")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validUpdateRequest()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("item-101"))
                .andExpect(jsonPath("$.name").value("Paneer Tikka"));
    }

    @Test
    void updateMenuItem_shouldReturn400ForInvalidRequest()
            throws Exception {
        String invalidRequest = """
                {
                    "name": "",
                    "category": "STARTERS",
                    "price": 0,
                    "vegetarian": true,
                    "available": true
                }
                """;

        mockMvc.perform(put("/api/v1/menu/items/{itemId}", "item-101")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidRequest))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(menuService);
    }

    @Test
    void deleteMenuItem_shouldReturn204() throws Exception {
        doNothing().when(menuService).deleteMenuItem("item-101");

        mockMvc.perform(delete("/api/v1/menu/items/{itemId}", "item-101"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(menuService).deleteMenuItem("item-101");
    }

    @Test
    void deleteMenuItem_shouldReturn404WhenNotFound() throws Exception {
        doThrow(new MenuItemNotFoundException(
                "Menu item not found with ID: unknown"))
                .when(menuService).deleteMenuItem("unknown");

        mockMvc.perform(delete("/api/v1/menu/items/{itemId}", "unknown"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}
