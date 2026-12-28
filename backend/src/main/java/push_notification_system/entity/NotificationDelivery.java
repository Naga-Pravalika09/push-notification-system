package push_notification_system.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import push_notification_system.enums.NotificationStatus;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(
        name = "notification_delivery",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_delivery_notification_device",
                        columnNames = {"notification_id", "device_id"}
                )
        }
)
public class NotificationDelivery {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "notification_id", nullable = false)
    private Notification notification;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "device_id")
    private Device device;

    @Column(name = "raw_token", length = 2048)
    private String rawToken;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10,
            columnDefinition = "VARCHAR(10)")
    private NotificationStatus status;

    @Column(nullable = false)
    private int attempts;

    @Column(name = "next_retry_at", nullable = false)
    private Instant nextRetryAt;

    @Column(name = "fcm_message_id", length = 255)
    private String fcmMessageId;

    @Column(name = "last_error", columnDefinition = "TEXT")
    private String lastError;

    @CreationTimestamp
    @Column(name = "created_at",
            nullable = false,
            updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "sent_at")
    private Instant sentAt;

    protected NotificationDelivery() {
    }

    private NotificationDelivery(Notification notification) {
        this.notification = Objects.requireNonNull(notification);
        this.status = NotificationStatus.QUEUED;
        this.attempts = 0;
        this.nextRetryAt = Instant.now();
    }

    public static NotificationDelivery forDevice(
            Notification notification,
            Device device) {

        NotificationDelivery delivery =
                new NotificationDelivery(notification);

        delivery.device = Objects.requireNonNull(device);

        return delivery;
    }

    public static NotificationDelivery forRawToken(
            Notification notification,
            String rawToken) {

        if (rawToken == null || rawToken.isBlank()) {
            throw new IllegalArgumentException(
                    "Raw token is required"
            );
        }

        NotificationDelivery delivery =
                new NotificationDelivery(notification);

        delivery.rawToken = rawToken;

        return delivery;
    }

    public void incrementAttempts() {
        this.attempts++;
    }

    public void markSent(String messageId) {
        this.fcmMessageId = Objects.requireNonNull(messageId);
        this.status = NotificationStatus.SENT;
        this.sentAt = Instant.now();
        this.lastError = null;
        this.rawToken = null;
    }

    public void markFailed(String reason) {
        this.status = NotificationStatus.FAILED;
        this.lastError = reason;
        this.sentAt = null;
        this.rawToken = null;
    }

    public void scheduleRetry(String reason, Instant retryAt) {
        this.status = NotificationStatus.QUEUED;
        this.lastError = reason;
        this.nextRetryAt = Objects.requireNonNull(retryAt);
        this.sentAt = null;
    }

    public Long getId() {
        return id;
    }

    public Notification getNotification() {
        return notification;
    }

    public Device getDevice() {
        return device;
    }

    public String getRawToken() {
        return rawToken;
    }

    public NotificationStatus getStatus() {
        return status;
    }

    public int getAttempts() {
        return attempts;
    }

    public Instant getNextRetryAt() {
        return nextRetryAt;
    }

    public String getFcmMessageId() {
        return fcmMessageId;
    }

    public String getLastError() {
        return lastError;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Instant getSentAt() {
        return sentAt;
    }
}