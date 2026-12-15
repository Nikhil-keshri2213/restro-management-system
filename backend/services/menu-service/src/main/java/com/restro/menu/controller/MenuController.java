package com.restro.menu.controller;

import com.restro.menu.dto.request.CreateMenuItemRequest;
import com.restro.menu.dto.request.UpdateMenuItemRequest;
import com.restro.menu.dto.response.MenuItemResponse;
import com.restro.menu.enums.MenuCategory;
import com.restro.menu.service.MenuService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/menu")
@RequiredArgsConstructor
public class MenuController {

    private final MenuService menuService;

    @PostMapping("/items")
    public ResponseEntity<MenuItemResponse> createMenuItem(@Valid @RequestBody CreateMenuItemRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(menuService.createMenuItem(request));
    }

    @GetMapping("/restaurant/{restaurantId}")
    public ResponseEntity<List<MenuItemResponse>> getMenuByRestaurant(@PathVariable UUID restaurantId) {
        return ResponseEntity.ok(menuService.getMenuByRestaurant(restaurantId));
    }

    @GetMapping("/restaurant/{restaurantId}/available")
    public ResponseEntity<List<MenuItemResponse>> getAvailableMenu(@PathVariable UUID restaurantId) {
        return ResponseEntity.ok(menuService.getAvailableMenu(restaurantId));
    }

    @GetMapping("/restaurant/{restaurantId}/category/{category}")
    public ResponseEntity<List<MenuItemResponse>> getMenuByCategory(@PathVariable UUID restaurantId, @PathVariable MenuCategory category) {
        return ResponseEntity.ok(menuService.getMenuByCategory(restaurantId, category));
    }

    @GetMapping("/items/{itemId}")
    public ResponseEntity<MenuItemResponse> getMenuItemById(@PathVariable String itemId) {
        return ResponseEntity.ok(menuService.getMenuItemById(itemId));
    }

    @PutMapping("/items/{itemId}")
    public ResponseEntity<MenuItemResponse> updateMenuItem(@PathVariable String itemId, @Valid @RequestBody UpdateMenuItemRequest request) {
        return ResponseEntity.ok(menuService.updateMenuItem(itemId, request));
    }

    @DeleteMapping("/items/{itemId}")
    public ResponseEntity<Void> deleteMenuItem(@PathVariable String itemId) {
        menuService.deleteMenuItem(itemId);
        return ResponseEntity.noContent().build();
    }
}