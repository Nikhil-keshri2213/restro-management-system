
package com.restro.session.service;

import com.restro.session.client.TableServiceClient;
import com.restro.session.entities.DiningSession;
import com.restro.session.enums.SessionStatus;
import com.restro.session.exception.InvalidSessionStatusException;
import com.restro.session.exception.SessionNotFoundException;
import com.restro.session.exception.TableNotFoundException;
import com.restro.session.repository.DiningSessionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DiningSessionServiceTest {

    @Mock
    private DiningSessionRepository diningSessionRepository;

    @Mock
    private TableServiceClient tableServiceClient;

    @InjectMocks
    private DiningSessionService diningSessionService;

    private UUID tableId;
    private UUID sessionId;

    @BeforeEach
    void setUp() {
        tableId = UUID.randomUUID();
        sessionId = UUID.randomUUID();
    }

    // --------------------------------------------------
    // START SESSION TESTS
    // --------------------------------------------------

    @Test
    void startOrGetSession_shouldCreateNewSession_whenTableExists() {

        when(tableServiceClient.tableExists(tableId))
                .thenReturn(true);

        when(diningSessionRepository.findByTableIdAndStatus(
                tableId, SessionStatus.ACTIVE))
                .thenReturn(Optional.empty());

        when(diningSessionRepository.save(any(DiningSession.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        DiningSession result =
                diningSessionService.startOrGetSession(tableId);

        assertNotNull(result);
        assertEquals(tableId, result.getTableId());
        assertEquals(SessionStatus.ACTIVE, result.getStatus());
        assertFalse(result.isOrderPlaced());
        assertNotNull(result.getStartedAt());
        assertNotNull(result.getLastActivityAt());

        verify(tableServiceClient).tableExists(tableId);
        verify(diningSessionRepository).save(any(DiningSession.class));
    }

    @Test
    void startOrGetSession_shouldReturnExistingSession_whenActiveSessionExists() {

        DiningSession existingSession = new DiningSession();
        existingSession.setTableId(tableId);
        existingSession.setStatus(SessionStatus.ACTIVE);

        when(tableServiceClient.tableExists(tableId))
                .thenReturn(true);

        when(diningSessionRepository.findByTableIdAndStatus(
                tableId, SessionStatus.ACTIVE))
                .thenReturn(Optional.of(existingSession));

        DiningSession result =
                diningSessionService.startOrGetSession(tableId);

        assertSame(existingSession, result);

        verify(diningSessionRepository, never())
                .save(any(DiningSession.class));
    }

    @Test
    void startOrGetSession_shouldThrowTableNotFound_whenTableDoesNotExist() {

        when(tableServiceClient.tableExists(tableId))
                .thenReturn(false);

        assertThrows(
                TableNotFoundException.class,
                () -> diningSessionService.startOrGetSession(tableId)
        );

        verify(diningSessionRepository, never())
                .findByTableIdAndStatus(any(), any());

        verify(diningSessionRepository, never())
                .save(any(DiningSession.class));
    }

    // --------------------------------------------------
    // SESSION COMPLETION TESTS
    // --------------------------------------------------

    @Test
    void updateSessionStatus_shouldCompleteActiveSession() {

        DiningSession session = new DiningSession();
        session.setId(sessionId);
        session.setStatus(SessionStatus.ACTIVE);

        when(diningSessionRepository.findById(sessionId))
                .thenReturn(Optional.of(session));

        when(diningSessionRepository.save(session))
                .thenReturn(session);

        DiningSession result =
                diningSessionService.updateSessionStatus(
                        sessionId, SessionStatus.COMPLETED
                );

        assertEquals(SessionStatus.COMPLETED, result.getStatus());
        assertNotNull(result.getClosedAt());
        assertNotNull(result.getLastActivityAt());
        assertEquals(result.getClosedAt(), result.getLastActivityAt());

        verify(diningSessionRepository).save(session);
    }

    @Test
    void updateSessionStatus_shouldAbandonActiveSession() {

        DiningSession session = new DiningSession();
        session.setId(sessionId);
        session.setStatus(SessionStatus.ACTIVE);

        when(diningSessionRepository.findById(sessionId))
                .thenReturn(Optional.of(session));

        when(diningSessionRepository.save(session))
                .thenReturn(session);

        DiningSession result =
                diningSessionService.updateSessionStatus(
                        sessionId, SessionStatus.ABANDONED
                );

        assertEquals(SessionStatus.ABANDONED, result.getStatus());
        assertNotNull(result.getClosedAt());
        assertNotNull(result.getLastActivityAt());
        assertEquals(result.getClosedAt(), result.getLastActivityAt());

        verify(diningSessionRepository).save(session);
    }

    @Test
    void updateSessionStatus_shouldThrow_whenSessionDoesNotExist() {

        when(diningSessionRepository.findById(sessionId))
                .thenReturn(Optional.empty());

        assertThrows(
                SessionNotFoundException.class,
                () -> diningSessionService.updateSessionStatus(
                        sessionId, SessionStatus.COMPLETED
                )
        );

        verify(diningSessionRepository, never())
                .save(any(DiningSession.class));
    }

    // --------------------------------------------------
    // SESSION LIFECYCLE VALIDATION TESTS
    // --------------------------------------------------

    @Test
    void updateSessionStatus_shouldRejectNullStatus() {

        DiningSession session = new DiningSession();
        session.setId(sessionId);
        session.setStatus(SessionStatus.ACTIVE);

        when(diningSessionRepository.findById(sessionId))
                .thenReturn(Optional.of(session));

        assertThrows(
                InvalidSessionStatusException.class,
                () -> diningSessionService.updateSessionStatus(
                        sessionId, null
                )
        );

        verify(diningSessionRepository, never())
                .save(any(DiningSession.class));
    }

    @Test
    void updateSessionStatus_shouldRejectActiveTargetStatus() {

        DiningSession session = new DiningSession();
        session.setId(sessionId);
        session.setStatus(SessionStatus.ACTIVE);

        when(diningSessionRepository.findById(sessionId))
                .thenReturn(Optional.of(session));

        assertThrows(
                InvalidSessionStatusException.class,
                () -> diningSessionService.updateSessionStatus(
                        sessionId, SessionStatus.ACTIVE
                )
        );

        verify(diningSessionRepository, never())
                .save(any(DiningSession.class));
    }

    @Test
    void updateSessionStatus_shouldRejectAlreadyClosedSession() {

        DiningSession session = new DiningSession();
        session.setId(sessionId);
        session.setStatus(SessionStatus.COMPLETED);

        when(diningSessionRepository.findById(sessionId))
                .thenReturn(Optional.of(session));

        assertThrows(
                InvalidSessionStatusException.class,
                () -> diningSessionService.updateSessionStatus(
                        sessionId, SessionStatus.ABANDONED
                )
        );

        verify(diningSessionRepository, never())
                .save(any(DiningSession.class));
    }

    // --------------------------------------------------
    // GET SESSION TESTS
    // --------------------------------------------------

    @Test
    void getSessionById_shouldReturnSession_whenFound() {

        DiningSession session = new DiningSession();
        session.setId(sessionId);
        session.setStatus(SessionStatus.ACTIVE);

        when(diningSessionRepository.findById(sessionId))
                .thenReturn(Optional.of(session));

        DiningSession result =
                diningSessionService.getSessionById(sessionId);

        assertSame(session, result);
    }

    @Test
    void getSessionById_shouldThrow_whenSessionNotFound() {

        when(diningSessionRepository.findById(sessionId))
                .thenReturn(Optional.empty());

        assertThrows(
                SessionNotFoundException.class,
                () -> diningSessionService.getSessionById(sessionId)
        );
    }
}
