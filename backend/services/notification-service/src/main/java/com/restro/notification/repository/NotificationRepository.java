package com.restro.notification.repository;

import com.restro.notification.entities.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface NotificationRepository
        extends JpaRepository<Notification, UUID> {

    Optional<Notification> findByEventId(UUID eventId);

    boolean existsByEventId(UUID eventId);

    List<Notification>
    findTop50ByStatusAndAttemptsLessThanAndNextAttemptAtLessThanEqualOrderByNextAttemptAtAsc(
            String status,
            Integer attempts,
            Instant currentTime
    );
}