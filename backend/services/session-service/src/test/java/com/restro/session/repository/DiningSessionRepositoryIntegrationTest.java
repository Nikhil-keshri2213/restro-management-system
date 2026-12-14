package com.restro.session.repository;

import com.restro.session.entities.DiningSession;
import com.restro.session.enums.SessionStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DataJpaTest
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class DiningSessionRepositoryIntegrationTest {

    @Container
    static final PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:16")
                    .withDatabaseName("session_test_db")
                    .withUsername("test")
                    .withPassword("test");

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.datasource.driver-class-name",
                postgres::getDriverClassName);
    }

    @Autowired
    private DiningSessionRepository repository;

    @Test
    void saveAndRetrieveSession_shouldPersistInDatabase() {
        UUID tableId = UUID.randomUUID();

        DiningSession session = createActiveSession(tableId);

        DiningSession saved = repository.saveAndFlush(session);

        DiningSession retrieved = repository.findById(saved.getId())
                .orElseThrow();

        assertThat(retrieved.getId()).isNotNull();
        assertThat(retrieved.getTableId()).isEqualTo(tableId);
        assertThat(retrieved.getStatus()).isEqualTo(SessionStatus.ACTIVE);
        assertThat(retrieved.isOrderPlaced()).isFalse();
        assertThat(retrieved.getStartedAt()).isNotNull();
    }

    @Test
    void findByTableIdAndStatus_shouldReturnActiveSession() {
        UUID tableId = UUID.randomUUID();

        DiningSession saved = repository.saveAndFlush(
                createActiveSession(tableId));

        var result = repository.findByTableIdAndStatus(
                tableId, SessionStatus.ACTIVE);

        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(saved.getId());
    }

    @Test
    void saveMultipleActiveSessionsForSameTable_shouldFail() {
        UUID tableId = UUID.randomUUID();

        repository.saveAndFlush(createActiveSession(tableId));

        DiningSession secondSession = createActiveSession(tableId);

        assertThrows(DataIntegrityViolationException.class,
                () -> repository.saveAndFlush(secondSession));
    }

    @Test
    void saveHistoricalSessionsForSameTable_shouldSucceed() {
        UUID tableId = UUID.randomUUID();

        DiningSession completed = createClosedSession(
                tableId, SessionStatus.COMPLETED);

        DiningSession abandoned = createClosedSession(
                tableId, SessionStatus.ABANDONED);

        repository.saveAndFlush(completed);
        repository.saveAndFlush(abandoned);

        assertThat(repository.findAll())
                .hasSize(2);
    }

    @Test
    void existsByTableIdAndStatus_shouldReturnTrueForActiveSession() {
        UUID tableId = UUID.randomUUID();

        repository.saveAndFlush(createActiveSession(tableId));

        assertThat(repository.existsByTableIdAndStatus(
                tableId, SessionStatus.ACTIVE)).isTrue();
    }

    private DiningSession createActiveSession(UUID tableId) {
        DiningSession session = new DiningSession();

        session.setTableId(tableId);
        session.setStatus(SessionStatus.ACTIVE);
        session.setStartedAt(Instant.now());
        session.setLastActivityAt(Instant.now());
        session.setOrderPlaced(false);

        return session;
    }

    private DiningSession createClosedSession(
            UUID tableId, SessionStatus status) {

        DiningSession session = new DiningSession();

        Instant now = Instant.now();

        session.setTableId(tableId);
        session.setStatus(status);
        session.setStartedAt(now.minusSeconds(300));
        session.setLastActivityAt(now);
        session.setOrderPlaced(false);
        session.setClosedAt(now);

        return session;
    }
}
