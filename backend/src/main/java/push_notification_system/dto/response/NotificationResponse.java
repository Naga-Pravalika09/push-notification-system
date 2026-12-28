package push_notification_system.dto.response;

import push_notification_system.enums.NotificationStatus;

import java.time.Instant;

// Summary used in paginated notification history
public record NotificationResponse(
        Long id,
        Long userId,
        Long templateId,
        String renderedTitle,
        String renderedBody,
        String renderedLink,
        NotificationStatus status,
        int attempts,
        String lastError,
        Instant createdAt,
        Instant sentAt
) {
}