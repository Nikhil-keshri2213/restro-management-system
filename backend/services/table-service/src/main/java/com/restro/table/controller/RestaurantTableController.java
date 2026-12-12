package com.restro.table.controller;

import com.restro.table.dto.request.CreateTableRequest;
import com.restro.table.dto.request.UpdateTableStatusRequest;
import com.restro.table.dto.response.TableResponse;
import com.restro.table.enums.TableStatus;
import com.restro.table.service.RestaurantTableService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/tables")
@RequiredArgsConstructor
public class RestaurantTableController {

    private final RestaurantTableService tableService;

    @PostMapping
    public ResponseEntity<TableResponse> createTable(@Valid @RequestBody CreateTableRequest request) {
        TableResponse response = tableService.createTable(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{tableId}")
    public ResponseEntity<TableResponse> getTableById(@PathVariable UUID tableId) {
        return ResponseEntity.ok(tableService.getTableById(tableId));
    }

    @GetMapping("/restaurant/{restaurantId}")
    public ResponseEntity<List<TableResponse>> getTablesByRestaurant(@PathVariable UUID restaurantId, @RequestParam(required = false) TableStatus status) {
        if (status != null) {
            return ResponseEntity.ok(tableService.getTablesByRestaurantAndStatus(restaurantId, status));
        }
        return ResponseEntity.ok(tableService.getTablesByRestaurant(restaurantId));
    }

    @PatchMapping("/{tableId}/status")
    public ResponseEntity<TableResponse> updateTableStatus(@PathVariable UUID tableId, @Valid @RequestBody UpdateTableStatusRequest request) {
        TableResponse response = tableService.updateTableStatus(tableId, request.status());
        return ResponseEntity.ok(response);
    }
}