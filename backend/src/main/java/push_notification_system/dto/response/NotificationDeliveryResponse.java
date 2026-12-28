package push_notification_system.dto.response;

import push_notification_system.enums.NotificationStatus;

import java.time.Instant;

// Individual device delivery result without raw tokens
public record NotificationDeliveryResponse(
        Long deviceId,
        NotificationStatus status,
        int attempts,
        String fcmMessageId,
        String lastError,
        Instant sentAt
) {
}