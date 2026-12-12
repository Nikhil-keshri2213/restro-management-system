
package com.restro.table.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.restro.table.dto.request.CreateTableRequest;
import com.restro.table.dto.request.UpdateTableStatusRequest;
import com.restro.table.dto.response.TableResponse;
import com.restro.table.enums.TableStatus;
import com.restro.table.exception.DuplicateTableException;
import com.restro.table.exception.InvalidTableStatusException;
import com.restro.table.exception.TableNotFoundException;
import com.restro.table.service.RestaurantTableService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(RestaurantTableController.class)
class RestaurantTableControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private RestaurantTableService service;

    private UUID restaurantId;
    private UUID tableId;
    private CreateTableRequest createRequest;
    private TableResponse tableResponse;

    @BeforeEach
    void setUp() {

        restaurantId = UUID.randomUUID();
        tableId = UUID.randomUUID();

        createRequest = new CreateTableRequest(
                restaurantId,
                "T-01",
                (short) 4
        );

        tableResponse = new TableResponse(
                tableId,
                restaurantId,
                "T-01",
                (short) 4,
                TableStatus.VACANT,
                Instant.parse("2026-12-12T10:00:00Z"),
                Instant.parse("2026-12-12T10:00:00Z")
        );
    }

    // 1. Create table successfully

    @Test
    void createTable_ShouldReturn201_WhenRequestIsValid() throws Exception {

        when(service.createTable(any(CreateTableRequest.class)))
                .thenReturn(tableResponse);

        mockMvc.perform(post("/api/v1/tables")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(tableId.toString()))
                .andExpect(jsonPath("$.restaurantId").value(restaurantId.toString()))
                .andExpect(jsonPath("$.tableNumber").value("T-01"))
                .andExpect(jsonPath("$.capacity").value(4))
                .andExpect(jsonPath("$.status").value("VACANT"));

        verify(service).createTable(any(CreateTableRequest.class));
    }

    // 2. Get table by ID

    @Test
    void getTableById_ShouldReturn200_WhenTableExists() throws Exception {

        when(service.getTableById(tableId))
                .thenReturn(tableResponse);

        mockMvc.perform(get("/api/v1/tables/{tableId}", tableId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(tableId.toString()))
                .andExpect(jsonPath("$.tableNumber").value("T-01"))
                .andExpect(jsonPath("$.status").value("VACANT"));

        verify(service).getTableById(tableId);
    }

    // 3. Get table by ID when table does not exist

    @Test
    void getTableById_ShouldReturn404_WhenTableDoesNotExist() throws Exception {

        when(service.getTableById(tableId))
                .thenThrow(new TableNotFoundException(tableId));

        mockMvc.perform(get("/api/v1/tables/{tableId}", tableId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message")
                .value("Restaurant table not found with ID: " + tableId))
                .andExpect(jsonPath("$.path")
                .value("/api/v1/tables/" + tableId));

        verify(service).getTableById(tableId);
    }

    // 4. Invalid UUID format

    @Test
    void getTableById_ShouldReturn400_WhenUUIDIsInvalid() throws Exception {

        mockMvc.perform(get("/api/v1/tables/not-a-valid-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message")
                .value("Invalid value for parameter: tableId. Expected type: UUID"));

        verifyNoInteractions(service);
    }

    // 5. Get all tables for a restaurant

    @Test
    void getTablesByRestaurant_ShouldReturn200() throws Exception {

        when(service.getTablesByRestaurant(restaurantId))
                .thenReturn(List.of(tableResponse));

        mockMvc.perform(get("/api/v1/tables/restaurant/{restaurantId}", restaurantId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(tableId.toString()))
                .andExpect(jsonPath("$[0].tableNumber").value("T-01"))
                .andExpect(jsonPath("$[0].status").value("VACANT"));

        verify(service).getTablesByRestaurant(restaurantId);
    }

    // 6. Filter tables by status

    @Test
    void getTablesByRestaurant_ShouldReturnFilteredTables_WhenStatusIsProvided() throws Exception {

        when(service.getTablesByRestaurantAndStatus(restaurantId, TableStatus.VACANT)).thenReturn(List.of(tableResponse));

        mockMvc.perform(get("/api/v1/tables/restaurant/{restaurantId}", restaurantId)
                .param("status", "VACANT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("VACANT"));

        verify(service).getTablesByRestaurantAndStatus(
                restaurantId,
                TableStatus.VACANT
        );
    }

    // 7. Update table status successfully

    @Test
    void updateTableStatus_ShouldReturn200_WhenTransitionIsValid() throws Exception {

        TableResponse occupiedResponse = new TableResponse(
                tableId,
                restaurantId,
                "T-01",
                (short) 4,
                TableStatus.OCCUPIED,
                tableResponse.createdAt(),
                Instant.parse("2026-12-12T10:05:00Z")
        );

        when(service.updateTableStatus(tableId, TableStatus.OCCUPIED)).thenReturn(occupiedResponse);

        UpdateTableStatusRequest request = new UpdateTableStatusRequest(TableStatus.OCCUPIED);

        mockMvc.perform(patch("/api/v1/tables/{tableId}/status", tableId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(tableId.toString()))
                .andExpect(jsonPath("$.status").value("OCCUPIED"));

        verify(service).updateTableStatus(tableId, TableStatus.OCCUPIED);
    }

    // 8. Invalid status transition

    @Test
    void updateTableStatus_ShouldReturn400_WhenTransitionIsInvalid()throws Exception {

        when(service.updateTableStatus(tableId, TableStatus.VACANT))
                .thenThrow(new InvalidTableStatusException("Cannot change table status from OCCUPIED to VACANT"));

        UpdateTableStatusRequest request = new UpdateTableStatusRequest(TableStatus.VACANT);

        mockMvc.perform(patch("/api/v1/tables/{tableId}/status", tableId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                .value("Cannot change table status from OCCUPIED to VACANT"));

        verify(service).updateTableStatus(tableId, TableStatus.VACANT);
    }

    // 9. Duplicate table

    @Test
    void createTable_ShouldReturn409_WhenTableAlreadyExists() throws Exception {

        when(service.createTable(any(CreateTableRequest.class)))
                .thenThrow(new DuplicateTableException("Table T-01 already exists for this restaurant"));

        mockMvc.perform(post("/api/v1/tables")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message")
                .value("Table already exists with number: Table T-01 already exists for this restaurant"));

        verify(service).createTable(any(CreateTableRequest.class));
    }

    // 10. Missing required field

    @Test
    void createTable_ShouldReturn400_WhenTableNumberIsMissing() throws Exception {

        String invalidRequest = """
                {
                    "restaurantId": "%s",
                    "capacity": 4
                }
                """.formatted(restaurantId);

        mockMvc.perform(post("/api/v1/tables")
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidRequest))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                .value("tableNumber: Table number is required"));

        verifyNoInteractions(service);
    }

    // 11. Invalid capacity

    @Test
    void createTable_ShouldReturn400_WhenCapacityIsZero() throws Exception {

        String invalidRequest = """
                {
                    "restaurantId": "%s",
                    "tableNumber": "T-02",
                    "capacity": 0
                }
                """.formatted(restaurantId);

        mockMvc.perform(post("/api/v1/tables")
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidRequest))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                .value("capacity: Table capacity must be greater than zero"));

        verifyNoInteractions(service);
    }
}