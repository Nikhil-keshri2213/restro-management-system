package com.restro.session.service;

import com.restro.session.entities.DiningSession;
import com.restro.session.enums.SessionStatus;
import com.restro.session.repository.DiningSessionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class SessionTimeoutScheduler {

    private final DiningSessionRepository diningSessionRepository;
    private final DiningSessionService diningSessionService;

    @Value("${restro.session.timeout-minutes:30}")
    private long timeoutMinutes;

    @Scheduled(
            fixedDelayString = "${restro.session.cleanup-interval-ms:60000}"
    )
    public void abandonExpiredSessions() {

        Instant cutoff = Instant.now().minus(
                Duration.ofMinutes(timeoutMinutes)
        );

        List<DiningSession> expiredSessions =
                diningSessionRepository.findByStatusAndLastActivityAtBefore(
                        SessionStatus.ACTIVE,
                        cutoff
                );

        if (expiredSessions.isEmpty()) {
            return;
        }

        log.info(
                "Found {} sessions eligible for inactivity timeout",
                expiredSessions.size()
        );

        for (DiningSession session : expiredSessions) {
            try {
                diningSessionService.updateSessionStatus(
                        session.getId(),
                        SessionStatus.ABANDONED
                );

                log.info(
                        "Session {} automatically abandoned due to inactivity",
                        session.getId()
                );

            } catch (Exception exception) {
                log.error(
                        "Failed to abandon expired session {}",
                        session.getId(),
                        exception
                );
            }
        }
    }
}