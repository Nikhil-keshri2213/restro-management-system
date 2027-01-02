
package com.restro.notification.scheduler;

import com.restro.notification.entities.Notification;
import com.restro.notification.repository.NotificationRepository;
import com.restro.notification.service.NotificationService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationRetrySchedulerTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private NotificationRetryScheduler notificationRetryScheduler;

    private Notification createFailedNotification() {

        return Notification.builder()
                .id(UUID.randomUUID())
                .eventId(UUID.randomUUID())
                .billId(UUID.randomUUID())
                .billNumber("RST-TEST-001")
                .customerName("Test Customer")
                .customerEmail("test@example.com")
                .notificationType("BILL_PAID_EMAIL")
                .status("FAILED")
                .attempts(1)
                .createdAt(Instant.now())
                .nextAttemptAt(Instant.now())
                .build();
    }

    @Test
    void shouldRetryAllEligibleFailedNotifications() {

        Notification notification1 = createFailedNotification();
        Notification notification2 = createFailedNotification();

        when(notificationRepository
                .findTop50ByStatusAndAttemptsLessThanAndNextAttemptAtLessThanEqualOrderByNextAttemptAtAsc(
                        eq("FAILED"),
                        eq(3),
                        any(Instant.class)
                ))
                .thenReturn(List.of(notification1, notification2));

        notificationRetryScheduler.retryFailedNotifications();

        verify(notificationService).retryFailedNotification(notification1);
        verify(notificationService).retryFailedNotification(notification2);

        verify(notificationRepository).findTop50ByStatusAndAttemptsLessThanAndNextAttemptAtLessThanEqualOrderByNextAttemptAtAsc(
                eq("FAILED"),
                eq(3),
                any(Instant.class)
        );
    }

    @Test
    void shouldDoNothingWhenNoFailedNotificationsExist() {

        when(notificationRepository
                .findTop50ByStatusAndAttemptsLessThanAndNextAttemptAtLessThanEqualOrderByNextAttemptAtAsc(
                        eq("FAILED"),
                        eq(3),
                        any(Instant.class)
                ))
                .thenReturn(List.of());

        notificationRetryScheduler.retryFailedNotifications();

        verifyNoInteractions(notificationService);
    }

    @Test
    void shouldContinueProcessingWhenOneNotificationRetryThrows() {

        Notification notification1 = createFailedNotification();
        Notification notification2 = createFailedNotification();

        when(notificationRepository
                .findTop50ByStatusAndAttemptsLessThanAndNextAttemptAtLessThanEqualOrderByNextAttemptAtAsc(
                        eq("FAILED"),
                        eq(3),
                        any(Instant.class)
                ))
                .thenReturn(List.of(notification1, notification2));

        doThrow(new RuntimeException("Unexpected retry error"))
                .when(notificationService)
                .retryFailedNotification(notification1);

        assertDoesNotThrow(
                () -> notificationRetryScheduler.retryFailedNotifications()
        );

        verify(notificationService).retryFailedNotification(notification1);
        verify(notificationService).retryFailedNotification(notification2);
    }
}
