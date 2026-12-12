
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

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RestaurantTableServiceTest {

    @Mock
    private RestaurantTableRepository repository;

    @Mock
    private RestaurantTableMapper mapper;

    @InjectMocks
    private RestaurantTableService service;

    private CreateTableRequest request;
    private RestaurantTable table;
    private TableResponse response;

    private UUID restaurantId;
    private UUID tableId;

    @BeforeEach
    void setUp() {
        restaurantId = UUID.randomUUID();
        tableId = UUID.randomUUID();

        request = new CreateTableRequest(
                restaurantId,
                "T-01",
                (short) 4
        );

        table = new RestaurantTable();
        table.setId(tableId);
        table.setRestaurantId(restaurantId);
        table.setTableNumber("T-01");
        table.setCapacity((short) 4);
        table.setStatus(TableStatus.VACANT);

        response = new TableResponse(
                tableId,
                restaurantId,
                "T-01",
                (short) 4,
                TableStatus.VACANT,
                null,
                null
        );
    }

    // 1. Successful table creation

    @Test
    void createTable_ShouldReturnResponse_WhenTableIsValid() {

        when(repository.existsByRestaurantIdAndTableNumber(
                restaurantId, "T-01"
        )).thenReturn(false);

        when(mapper.toEntity(request)).thenReturn(table);
        when(repository.save(table)).thenReturn(table);
        when(mapper.toResponse(table)).thenReturn(response);

        TableResponse result = service.createTable(request);

        assertNotNull(result);
        assertEquals(tableId, result.id());
        assertEquals(restaurantId, result.restaurantId());
        assertEquals("T-01", result.tableNumber());
        assertEquals((short) 4, result.capacity());
        assertEquals(TableStatus.VACANT, result.status());

        verify(repository).save(table);
        verify(mapper).toResponse(table);
    }

    // 2. Duplicate table rejection

    @Test
    void createTable_ShouldThrowException_WhenTableAlreadyExists() {

        when(repository.existsByRestaurantIdAndTableNumber(
                restaurantId, "T-01"
        )).thenReturn(true);

        assertThrows(
                DuplicateTableException.class,
                () -> service.createTable(request)
        );

        verify(repository, never()).save(any(RestaurantTable.class));
        verify(mapper, never()).toEntity(any(CreateTableRequest.class));
    }

    // 3. Fetch table by ID

    @Test
    void getTableById_ShouldReturnResponse_WhenTableExists() {

        when(repository.findById(tableId)).thenReturn(Optional.of(table));
        when(mapper.toResponse(table)).thenReturn(response);

        TableResponse result = service.getTableById(tableId);

        assertNotNull(result);
        assertEquals(tableId, result.id());
        assertEquals("T-01", result.tableNumber());

        verify(repository).findById(tableId);
        verify(mapper).toResponse(table);
    }

    // 4. Table not found

    @Test
    void getTableById_ShouldThrowException_WhenTableDoesNotExist() {

        when(repository.findById(tableId)).thenReturn(Optional.empty());

        assertThrows(
                TableNotFoundException.class,
                () -> service.getTableById(tableId)
        );

        verify(mapper, never()).toResponse(any(RestaurantTable.class));
    }

    // 5. Fetch tables by restaurant

    @Test
    void getTablesByRestaurant_ShouldReturnTableList() {

        List<RestaurantTable> tables = List.of(table);

        when(repository.findByRestaurantId(restaurantId))
                .thenReturn(tables);

        when(mapper.toResponse(table)).thenReturn(response);

        List<TableResponse> result =
                service.getTablesByRestaurant(restaurantId);

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("T-01", result.get(0).tableNumber());

        verify(repository).findByRestaurantId(restaurantId);
    }

    // 6. Fetch tables by restaurant and status

    @Test
    void getTablesByRestaurantAndStatus_ShouldReturnFilteredList() {

        when(repository.findByRestaurantIdAndStatus(
                restaurantId, TableStatus.VACANT
        )).thenReturn(List.of(table));

        when(mapper.toResponse(table)).thenReturn(response);

        List<TableResponse> result =
                service.getTablesByRestaurantAndStatus(
                        restaurantId,
                        TableStatus.VACANT
                );

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(TableStatus.VACANT, result.get(0).status());

        verify(repository).findByRestaurantIdAndStatus(
                restaurantId, TableStatus.VACANT
        );
    }

    // 7. Valid status transition

    @Test
    void updateTableStatus_ShouldUpdateStatus_WhenTransitionIsValid() {

        when(repository.findById(tableId)).thenReturn(Optional.of(table));
        when(repository.save(table)).thenReturn(table);
        when(mapper.toResponse(table)).thenReturn(response);

        TableResponse result =
                service.updateTableStatus(tableId, TableStatus.OCCUPIED);

        assertNotNull(result);
        assertEquals(TableStatus.OCCUPIED, table.getStatus());

        verify(repository).save(table);
    }

    // 8. Invalid status transition

    @Test
    void updateTableStatus_ShouldThrowException_WhenTransitionIsInvalid() {

        table.setStatus(TableStatus.OCCUPIED);

        when(repository.findById(tableId)).thenReturn(Optional.of(table));

        assertThrows(
                InvalidTableStatusException.class,
                () -> service.updateTableStatus(
                        tableId,
                        TableStatus.VACANT
                )
        );

        verify(repository, never()).save(any(RestaurantTable.class));
    }
}
