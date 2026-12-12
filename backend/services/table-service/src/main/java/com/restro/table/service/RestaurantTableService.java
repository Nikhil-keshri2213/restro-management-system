package com.restro.table.service;

import com.restro.table.dto.request.CreateTableRequest;
import com.restro.table.dto.response.TableResponse;
import com.restro.table.entities.RestaurantTable;
import com.restro.table.enums.TableStatus;
import com.restro.table.exception.DuplicateTableException;
import com.restro.table.exception.InvalidTableStatusException;
import com.restro.table.exception.TableNotFoundException;
import com.restro.table.mapper.RestaurantTableMapper;
import com.restro.table.repository.RestaurantTableRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RestaurantTableService {

    private final RestaurantTableRepository tableRepository;
    private final RestaurantTableMapper tableMapper;

    @Transactional
    public TableResponse createTable(CreateTableRequest request) {

        boolean exists = tableRepository.existsByRestaurantIdAndTableNumber(request.restaurantId(), request.tableNumber());

        if (exists) {
            throw new DuplicateTableException(request.tableNumber());
        }

        RestaurantTable table = tableMapper.toEntity(request);
            table.setStatus(TableStatus.VACANT);

        RestaurantTable savedTable = tableRepository.save(table);

        return tableMapper.toResponse(savedTable);
    }

    @Transactional(readOnly = true)
    public TableResponse getTableById(UUID tableId) {

        RestaurantTable table = tableRepository.findById(tableId)
                .orElseThrow(() -> new TableNotFoundException(tableId));

        return tableMapper.toResponse(table);
    }

    @Transactional(readOnly = true)
    public List<TableResponse> getTablesByRestaurant(UUID restaurantId) {

        return tableRepository.findByRestaurantId(restaurantId)
                .stream()
                .map(tableMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TableResponse> getTablesByRestaurantAndStatus(UUID restaurantId, TableStatus status) {

        return tableRepository.findByRestaurantIdAndStatus(restaurantId, status)
                .stream()
                .map(tableMapper::toResponse)
                .toList();
    }

    @Transactional
    public TableResponse updateTableStatus(UUID tableId, TableStatus newStatus) {
        RestaurantTable table = tableRepository.findById(tableId)
            .orElseThrow(() -> new TableNotFoundException(tableId));

        TableStatus currentStatus = table.getStatus();

        boolean validTransition = switch (currentStatus) {
            case VACANT -> newStatus == TableStatus.OCCUPIED || newStatus == TableStatus.CLEANING;
            case OCCUPIED -> newStatus == TableStatus.CLEANING;
            case CLEANING -> newStatus == TableStatus.VACANT;
        };

        if (!validTransition) {
            throw new InvalidTableStatusException("Cannot change table status from "+ currentStatus + " to " + newStatus);
        }

        table.setStatus(newStatus);
        RestaurantTable updatedTable = tableRepository.save(table);
        return tableMapper.toResponse(updatedTable);
    }
}