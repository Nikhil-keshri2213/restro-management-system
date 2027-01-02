package com.restro.session.service;

import com.restro.session.client.TableServiceClient;
import com.restro.session.client.dto.TableServiceResponse;
import com.restro.session.dto.request.StartSessionRequest;
import com.restro.session.entities.DiningSession;
import com.restro.session.enums.SessionStatus;
import com.restro.session.exception.TableNotFoundException;
import com.restro.session.repository.DiningSessionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.restro.session.exception.SessionNotFoundException;
import com.restro.session.exception.InvalidSessionStatusException;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DiningSessionService {

    private final DiningSessionRepository diningSessionRepository;
    private final TableServiceClient tableServiceClient;

    @Transactional
    public DiningSession startOrGetSession(StartSessionRequest request) {

        // 1. Fetch table details from Table Service
        TableServiceResponse table = tableServiceClient.getTable(request.tableId());

        if (table == null) {
            throw new TableNotFoundException(request.tableId());
        }

        // 2. Validate table capacity
        if (request.numberOfPeople() > table.capacity()) {
            throw new InvalidSessionStatusException(
                    "Number of people exceeds table capacity of "
                            + table.capacity());
        }

        // 3. Reuse an existing active session
        var existingSession = diningSessionRepository.findByTableIdAndStatus(
                request.tableId(),
                SessionStatus.ACTIVE);

        if (existingSession.isPresent()) {
            DiningSession session = existingSession.get();

            // Prevent another customer from overwriting existing details
            if (!session.getCustomerEmail().equalsIgnoreCase(
                    request.customerEmail())) {
                throw new InvalidSessionStatusException(
                        "An active session already exists for this table");
            }

            return session;
        }

        // 4. Create new session
        return createNewSession(request);
    }

    private DiningSession createNewSession(StartSessionRequest request) {

        Instant now = Instant.now();

        DiningSession session = new DiningSession();

        session.setTableId(request.tableId());
        session.setCustomerName(request.customerName());
        session.setCustomerEmail(request.customerEmail());
        session.setNumberOfPeople(request.numberOfPeople());

        session.setStatus(SessionStatus.ACTIVE);
        session.setStartedAt(now);
        session.setLastActivityAt(now);
        session.setOrderPlaced(false);

        return diningSessionRepository.save(session);
    }

    @Transactional
    public DiningSession updateSessionStatus(
            UUID sessionId,
            SessionStatus newStatus) {
        DiningSession session = diningSessionRepository.findById(sessionId)
                .orElseThrow(() -> new SessionNotFoundException(sessionId));

        if (session.getStatus() != SessionStatus.ACTIVE) {
            throw new InvalidSessionStatusException(
                    "Only active sessions can be updated");
        }

        if (newStatus == null) {
            throw new InvalidSessionStatusException(
                    "Session status cannot be null");
        }

        if (newStatus != SessionStatus.COMPLETED
                && newStatus != SessionStatus.ABANDONED) {
            throw new InvalidSessionStatusException(
                    "Only COMPLETED or ABANDONED status is allowed");
        }

        Instant now = Instant.now();

        session.setStatus(newStatus);
        session.setClosedAt(now);
        session.setLastActivityAt(now);

        return diningSessionRepository.save(session);
    }

    @Transactional(readOnly = true)
    public DiningSession getSessionById(UUID sessionId) {
        return diningSessionRepository.findById(sessionId).orElseThrow(() -> new SessionNotFoundException(sessionId));
    }

    @Transactional
    public DiningSession updateSessionActivity(UUID sessionId) {

        DiningSession session = diningSessionRepository.findById(sessionId)
                .orElseThrow(() -> new SessionNotFoundException(sessionId));

        if (session.getStatus() != SessionStatus.ACTIVE) {
            throw new InvalidSessionStatusException(
                    "Only active sessions can record activity");
        }

        session.setLastActivityAt(Instant.now());

        return diningSessionRepository.save(session);
    }
}