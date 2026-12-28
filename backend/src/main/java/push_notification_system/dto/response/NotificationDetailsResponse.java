package push_notification_system.dto.response;

import push_notification_system.enums.NotificationStatus;

import java.time.Instant;
import java.util.List;

// Detailed notification with individual delivery outcomes
public record NotificationDetailsResponse(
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
        Instant sentAt,
        List<NotificationDeliveryResponse> deliveries
) {

    public NotificationDetailsResponse {
        deliveries = List.copyOf(deliveries);
    }
}