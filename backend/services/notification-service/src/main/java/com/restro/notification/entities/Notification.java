
package com.restro.notification.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
    name = "notifications",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_notification_event_id",
            columnNames = "event_id"
        )
    },
    indexes = {
        @Index(
            name = "idx_notification_status_created_at",
            columnList = "status, created_at"
        ),
        @Index(
            name = "idx_notification_bill_id",
            columnList = "bill_id"
        )
    }
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    // Unique event ID prevents duplicate processing.
    @Column(name = "event_id", nullable = false, unique = true)
    private UUID eventId;

    @Column(name = "bill_id", nullable = false)
    private UUID billId;

    @Column(name = "bill_number", nullable = false, length = 50)
    private String billNumber;

    @Column(name = "customer_name", nullable = false, length = 100)
    private String customerName;

    @Column(name = "customer_email", nullable = false, length = 150)
    private String customerEmail;

    @Column(name = "notification_type", nullable = false, length = 50)
    private String notificationType;

    @Column(name = "status", nullable = false, length = 30)
    private String status;

    @Column(name = "attempts", nullable = false)
    private Integer attempts;

    @Column(name = "last_error", columnDefinition = "TEXT")
    private String lastError;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "sent_at")
    private Instant sentAt;

    @Column(name = "event_payload", columnDefinition = "TEXT")
    private String eventPayload;

    @Column(name = "next_attempt_at")
    private Instant nextAttemptAt;
}
