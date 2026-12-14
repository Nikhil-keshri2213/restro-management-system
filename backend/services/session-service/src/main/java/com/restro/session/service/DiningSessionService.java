package com.restro.session.service;

import com.restro.session.client.TableServiceClient;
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
    public DiningSession startOrGetSession(UUID tableId) {

        // 1. Validate table through Table Service
        boolean tableExists = tableServiceClient.tableExists(tableId);

        if (!tableExists) {
            throw new TableNotFoundException(tableId);
        }

        // 2. Reuse existing active session
        return diningSessionRepository
                .findByTableIdAndStatus(tableId, SessionStatus.ACTIVE)
                .orElseGet(() -> createNewSession(tableId));
    }

    private DiningSession createNewSession(UUID tableId) {

        // 3. Create new dining session
        DiningSession session = new DiningSession();

        session.setTableId(tableId);
        session.setStatus(SessionStatus.ACTIVE);
        session.setStartedAt(Instant.now());
        session.setLastActivityAt(Instant.now());
        session.setOrderPlaced(false);

        // 4. Persist session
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