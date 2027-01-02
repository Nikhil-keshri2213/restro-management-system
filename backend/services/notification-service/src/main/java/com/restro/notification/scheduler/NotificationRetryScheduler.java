
package com.restro.notification.scheduler;

import com.restro.notification.entities.Notification;
import com.restro.notification.repository.NotificationRepository;
import com.restro.notification.service.NotificationService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationRetryScheduler {

    private static final int MAX_ATTEMPTS = 3;

    private final NotificationRepository notificationRepository;
    private final NotificationService notificationService;

    @Scheduled(
            fixedDelayString =
                    "${restro.notification.retry.poll-interval:30000}"
    )
    public void retryFailedNotifications() {

        List<Notification> notifications =
                notificationRepository
                        .findTop50ByStatusAndAttemptsLessThanAndNextAttemptAtLessThanEqualOrderByNextAttemptAtAsc(
                                "FAILED",
                                MAX_ATTEMPTS,
                                Instant.now()
                        );

        if (notifications.isEmpty()) {
            log.debug("No failed notifications available for retry.");
            return;
        }

        log.info("Found {} notifications eligible for retry.",
                notifications.size());

        for (Notification notification : notifications) {
            try {
                notificationService.retryFailedNotification(notification);
            } catch (Exception exception) {
                log.error(
                        "Retry processing failed for notification ID: {}",
                        notification.getId(),
                        exception
                );
            }
        }
    }
}
