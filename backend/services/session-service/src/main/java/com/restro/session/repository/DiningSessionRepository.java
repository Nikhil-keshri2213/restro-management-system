package com.restro.session.repository;

import com.restro.session.entities.DiningSession;
import com.restro.session.enums.SessionStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DiningSessionRepository extends JpaRepository<DiningSession, UUID> {

    Optional<DiningSession> findByTableIdAndStatus(
            UUID tableId,
            SessionStatus status
    );

    boolean existsByTableIdAndStatus(
            UUID tableId,
            SessionStatus status
    );

    List<DiningSession> findByStatusAndLastActivityAtBefore(
            SessionStatus status,
            Instant cutoff
    );
}