package push_notification_system.dto.response;

import push_notification_system.enums.NotificationStatus;

// Immediate response after notification submission
public record NotificationAcceptedResponse(
        Long id,
        NotificationStatus status
) {
}