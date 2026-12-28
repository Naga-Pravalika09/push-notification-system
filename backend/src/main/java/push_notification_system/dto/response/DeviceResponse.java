package push_notification_system.dto.response;

import push_notification_system.enums.DevicePlatform;

import java.time.Instant;

// Excludes the sensitive FCM registration token
public record DeviceResponse(
        Long id,
        Long userId,
        DevicePlatform platform,
        Instant createdAt,
        Instant lastSeenAt
) {
}