
package com.restro.table.repository;

import com.restro.table.entities.RestaurantTable;
import com.restro.table.enums.TableStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Testcontainers
class RestaurantTableRepositoryIT {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16")
            .withDatabaseName("table_test_db")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private RestaurantTableRepository repository;

    @Test
    void saveAndFindTable_ShouldPersistDataInPostgres() {
        UUID restaurantId = UUID.randomUUID();

        RestaurantTable table = new RestaurantTable();
        table.setRestaurantId(restaurantId);
        table.setTableNumber("T-INT-01");
        table.setCapacity((short) 4);
        table.setStatus(TableStatus.VACANT);

        RestaurantTable saved = repository.saveAndFlush(table);

        RestaurantTable retrieved = repository.findById(saved.getId())
                .orElseThrow();

        assertEquals(restaurantId, retrieved.getRestaurantId());
        assertEquals("T-INT-01", retrieved.getTableNumber());
        assertEquals((short) 4, retrieved.getCapacity());
        assertEquals(TableStatus.VACANT, retrieved.getStatus());
        assertNotNull(retrieved.getCreatedAt());
        assertNotNull(retrieved.getUpdatedAt());
    }

    @Test
    void shouldRejectDuplicateTableNumberForSameRestaurant() {
        UUID restaurantId = UUID.randomUUID();

        RestaurantTable firstTable = new RestaurantTable();
        firstTable.setRestaurantId(restaurantId);
        firstTable.setTableNumber("T-INT-02");
        firstTable.setCapacity((short) 4);
        firstTable.setStatus(TableStatus.VACANT);

        repository.saveAndFlush(firstTable);

        RestaurantTable duplicateTable = new RestaurantTable();
        duplicateTable.setRestaurantId(restaurantId);
        duplicateTable.setTableNumber("T-INT-02");
        duplicateTable.setCapacity((short) 6);
        duplicateTable.setStatus(TableStatus.VACANT);

        assertThrows(
                DataIntegrityViolationException.class,
                () -> repository.saveAndFlush(duplicateTable));
    }

    @Test
    void shouldAllowSameTableNumberForDifferentRestaurants() {
        RestaurantTable firstTable = new RestaurantTable();
        firstTable.setRestaurantId(UUID.randomUUID());
        firstTable.setTableNumber("T-01");
        firstTable.setCapacity((short) 4);
        firstTable.setStatus(TableStatus.VACANT);

        RestaurantTable secondTable = new RestaurantTable();
        secondTable.setRestaurantId(UUID.randomUUID());
        secondTable.setTableNumber("T-01");
        secondTable.setCapacity((short) 6);
        secondTable.setStatus(TableStatus.VACANT);

        repository.saveAndFlush(firstTable);
        repository.saveAndFlush(secondTable);

        assertEquals("T-01", firstTable.getTableNumber());
        assertEquals("T-01", secondTable.getTableNumber());
        assertNotEquals(firstTable.getRestaurantId(), secondTable.getRestaurantId());
    }

    @Test
    void shouldFindTablesByRestaurantId() {
        UUID restaurantId = UUID.randomUUID();

        RestaurantTable table = new RestaurantTable();
        table.setRestaurantId(restaurantId);
        table.setTableNumber("T-04");
        table.setCapacity((short) 4);
        table.setStatus(TableStatus.VACANT);

        repository.saveAndFlush(table);

        List<RestaurantTable> tables = repository.findByRestaurantId(restaurantId);

        assertFalse(tables.isEmpty());
        assertTrue(tables.stream()
                .allMatch(t -> t.getRestaurantId().equals(restaurantId)));
    }

    @Test
    void shouldFilterTablesByStatus() {
        UUID restaurantId = UUID.randomUUID();

        RestaurantTable vacantTable = new RestaurantTable();
        vacantTable.setRestaurantId(restaurantId);
        vacantTable.setTableNumber("T-05");
        vacantTable.setCapacity((short) 4);
        vacantTable.setStatus(TableStatus.VACANT);

        RestaurantTable occupiedTable = new RestaurantTable();
        occupiedTable.setRestaurantId(restaurantId);
        occupiedTable.setTableNumber("T-06");
        occupiedTable.setCapacity((short) 6);
        occupiedTable.setStatus(TableStatus.OCCUPIED);

        repository.saveAndFlush(vacantTable);
        repository.saveAndFlush(occupiedTable);

        List<RestaurantTable> vacantTables = repository.findByRestaurantIdAndStatus(
                restaurantId, TableStatus.VACANT);

        assertEquals(1, vacantTables.size());
        assertEquals(TableStatus.VACANT, vacantTables.get(0).getStatus());
    }

    @Test
    void shouldReturnEmptyListWhenRestaurantHasNoTables() {
        UUID restaurantId = UUID.randomUUID();

        List<RestaurantTable> tables = repository.findByRestaurantId(restaurantId);

        assertTrue(tables.isEmpty());
    }

    @Test
    void shouldPersistUpdatedTableStatus() {
        RestaurantTable table = new RestaurantTable();
        table.setRestaurantId(UUID.randomUUID());
        table.setTableNumber("T-07");
        table.setCapacity((short) 4);
        table.setStatus(TableStatus.VACANT);

        RestaurantTable savedTable = repository.saveAndFlush(table);

        savedTable.setStatus(TableStatus.OCCUPIED);
        repository.saveAndFlush(savedTable);

        RestaurantTable retrievedTable = repository.findById(savedTable.getId()).orElseThrow();

        assertEquals(TableStatus.OCCUPIED, retrievedTable.getStatus());
    }

    @Test
    void shouldRejectTableWithNullRestaurantId() {
        RestaurantTable table = new RestaurantTable();
        table.setRestaurantId(null);
        table.setTableNumber("T-08");
        table.setCapacity((short) 4);
        table.setStatus(TableStatus.VACANT);

        assertThrows(
                DataIntegrityViolationException.class,
                () -> repository.saveAndFlush(table));
    }

}
