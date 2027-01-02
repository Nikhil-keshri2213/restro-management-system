
package com.restro.session.service;

import com.restro.session.client.TableServiceClient;
import com.restro.session.client.dto.TableServiceResponse;
import com.restro.session.dto.request.StartSessionRequest;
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

    private static final String CUSTOMER_NAME = "Rahul";
    private static final String CUSTOMER_EMAIL = "rahul@example.com";
    private static final Integer NUMBER_OF_PEOPLE = 3;

    @BeforeEach
    void setUp() {
        tableId = UUID.randomUUID();
        sessionId = UUID.randomUUID();
    }

    private StartSessionRequest createRequest() {
        return new StartSessionRequest(
                tableId,
                CUSTOMER_NAME,
                CUSTOMER_EMAIL,
                NUMBER_OF_PEOPLE
        );
    }

    private TableServiceResponse createTableResponse(Short capacity) {
        return new TableServiceResponse(
                tableId,
                UUID.randomUUID(),
                "T-01",
                capacity,
                "VACANT"
        );
    }

    private DiningSession createActiveSession() {

        DiningSession session = new DiningSession();

        session.setId(sessionId);
        session.setTableId(tableId);
        session.setCustomerName(CUSTOMER_NAME);
        session.setCustomerEmail(CUSTOMER_EMAIL);
        session.setNumberOfPeople(NUMBER_OF_PEOPLE);
        session.setStatus(SessionStatus.ACTIVE);

        return session;
    }

    // --------------------------------------------------
    // START SESSION TESTS
    // --------------------------------------------------

    @Test
    void startOrGetSession_shouldCreateNewSession_whenTableExistsAndCapacityIsValid() {

        StartSessionRequest request = createRequest();

        when(tableServiceClient.getTable(tableId))
                .thenReturn(createTableResponse((short) 4));

        when(diningSessionRepository.findByTableIdAndStatus(
                tableId, SessionStatus.ACTIVE))
                .thenReturn(Optional.empty());

        when(diningSessionRepository.save(any(DiningSession.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        DiningSession result =
                diningSessionService.startOrGetSession(request);

        assertNotNull(result);
        assertEquals(tableId, result.getTableId());
        assertEquals(CUSTOMER_NAME, result.getCustomerName());
        assertEquals(CUSTOMER_EMAIL, result.getCustomerEmail());
        assertEquals(NUMBER_OF_PEOPLE, result.getNumberOfPeople());
        assertEquals(SessionStatus.ACTIVE, result.getStatus());

        assertFalse(result.isOrderPlaced());
        assertNotNull(result.getStartedAt());
        assertNotNull(result.getLastActivityAt());

        verify(tableServiceClient).getTable(tableId);

        verify(diningSessionRepository).save(
                argThat(session ->
                        session.getTableId().equals(tableId)
                        && session.getCustomerName().equals(CUSTOMER_NAME)
                        && session.getCustomerEmail().equals(CUSTOMER_EMAIL)
                        && session.getNumberOfPeople().equals(NUMBER_OF_PEOPLE)
                )
        );
    }

    @Test
    void startOrGetSession_shouldAllowPeopleEqualToTableCapacity() {

        StartSessionRequest request = createRequest();

        when(tableServiceClient.getTable(tableId))
                .thenReturn(createTableResponse((short) 3));

        when(diningSessionRepository.findByTableIdAndStatus(
                tableId, SessionStatus.ACTIVE))
                .thenReturn(Optional.empty());

        when(diningSessionRepository.save(any(DiningSession.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        DiningSession result =
                diningSessionService.startOrGetSession(request);

        assertEquals(3, result.getNumberOfPeople());

        verify(diningSessionRepository).save(any(DiningSession.class));
    }

    @Test
    void startOrGetSession_shouldThrow_whenNumberOfPeopleExceedsCapacity() {

        StartSessionRequest request = createRequest();

        when(tableServiceClient.getTable(tableId))
                .thenReturn(createTableResponse((short) 2));

        assertThrows(
                InvalidSessionStatusException.class,
                () -> diningSessionService.startOrGetSession(request)
        );

        verify(diningSessionRepository, never())
                .findByTableIdAndStatus(any(), any());

        verify(diningSessionRepository, never())
                .save(any(DiningSession.class));
    }

    @Test
    void startOrGetSession_shouldThrowTableNotFound_whenTableDoesNotExist() {

        StartSessionRequest request = createRequest();

        when(tableServiceClient.getTable(tableId))
                .thenReturn(null);

        assertThrows(
                TableNotFoundException.class,
                () -> diningSessionService.startOrGetSession(request)
        );

        verify(diningSessionRepository, never())
                .findByTableIdAndStatus(any(), any());

        verify(diningSessionRepository, never())
                .save(any(DiningSession.class));
    }

    @Test
    void startOrGetSession_shouldReturnExistingSession_whenSameCustomerAlreadyHasActiveSession() {

        StartSessionRequest request = createRequest();

        DiningSession existingSession = createActiveSession();

        when(tableServiceClient.getTable(tableId))
                .thenReturn(createTableResponse((short) 4));

        when(diningSessionRepository.findByTableIdAndStatus(
                tableId, SessionStatus.ACTIVE))
                .thenReturn(Optional.of(existingSession));

        DiningSession result =
                diningSessionService.startOrGetSession(request);

        assertSame(existingSession, result);

        verify(diningSessionRepository, never())
                .save(any(DiningSession.class));
    }

    @Test
    void startOrGetSession_shouldRejectDifferentCustomer_whenActiveSessionExists() {

        StartSessionRequest request = new StartSessionRequest(
                tableId,
                "Amit",
                "amit@example.com",
                2
        );

        DiningSession existingSession = createActiveSession();

        when(tableServiceClient.getTable(tableId))
                .thenReturn(createTableResponse((short) 4));

        when(diningSessionRepository.findByTableIdAndStatus(
                tableId, SessionStatus.ACTIVE))
                .thenReturn(Optional.of(existingSession));

        assertThrows(
                InvalidSessionStatusException.class,
                () -> diningSessionService.startOrGetSession(request)
        );

        verify(diningSessionRepository, never())
                .save(any(DiningSession.class));
    }

    @Test
    void startOrGetSession_shouldReuseSession_whenCustomerEmailDiffersOnlyByCase() {

        StartSessionRequest request = new StartSessionRequest(
                tableId,
                CUSTOMER_NAME,
                "RAHUL@EXAMPLE.COM",
                NUMBER_OF_PEOPLE
        );

        DiningSession existingSession = createActiveSession();

        when(tableServiceClient.getTable(tableId))
                .thenReturn(createTableResponse((short) 4));

        when(diningSessionRepository.findByTableIdAndStatus(
                tableId, SessionStatus.ACTIVE))
                .thenReturn(Optional.of(existingSession));

        DiningSession result =
                diningSessionService.startOrGetSession(request);

        assertSame(existingSession, result);

        verify(diningSessionRepository, never())
                .save(any(DiningSession.class));
    }

    // --------------------------------------------------
    // SESSION COMPLETION TESTS
    // --------------------------------------------------

    @Test
    void updateSessionStatus_shouldCompleteActiveSession() {

        DiningSession session = createActiveSession();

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

        DiningSession session = createActiveSession();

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

        DiningSession session = createActiveSession();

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

        DiningSession session = createActiveSession();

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

        DiningSession session = createActiveSession();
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

        DiningSession session = createActiveSession();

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
