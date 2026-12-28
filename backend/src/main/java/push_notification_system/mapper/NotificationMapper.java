package push_notification_system.mapper;

import push_notification_system.dto.response.NotificationAcceptedResponse;
import push_notification_system.dto.response.NotificationDeliveryResponse;
import push_notification_system.dto.response.NotificationDetailsResponse;
import push_notification_system.dto.response.NotificationResponse;
import push_notification_system.entity.Notification;
import push_notification_system.entity.NotificationDelivery;

import java.util.List;

// Convert notification entities into API responses
public final class NotificationMapper {

    private NotificationMapper() {
    }

    // Return the immediate submission result
    public static NotificationAcceptedResponse toAcceptedResponse(
            Notification notification) {

        return new NotificationAcceptedResponse(
                notification.getId(),
                notification.getStatus()
        );
    }

    // Map notification history without loading delivery details
    public static NotificationResponse toResponse(
            Notification notification) {

        return new NotificationResponse(
                notification.getId(),
                getUserId(notification),
                getTemplateId(notification),
                notification.getRenderedTitle(),
                notification.getRenderedBody(),
                notification.getRenderedLink(),
                notification.getStatus(),
                notification.getAttempts(),
                notification.getLastError(),
                notification.getCreatedAt(),
                notification.getSentAt()
        );
    }

    // Map individual delivery results without exposing tokens
    public static NotificationDeliveryResponse toDeliveryResponse(
            NotificationDelivery delivery) {

        Long deviceId = delivery.getDevice() == null
                ? null
                : delivery.getDevice().getId();

        return new NotificationDeliveryResponse(
                deviceId,
                delivery.getStatus(),
                delivery.getAttempts(),
                delivery.getFcmMessageId(),
                delivery.getLastError(),
                delivery.getSentAt()
        );
    }

    // Include delivery outcomes for the details endpoint
    public static NotificationDetailsResponse toDetailsResponse(
            Notification notification,
            List<NotificationDelivery> deliveries) {

        List<NotificationDeliveryResponse> results =
                deliveries.stream()
                        .map(NotificationMapper::toDeliveryResponse)
                        .toList();

        return new NotificationDetailsResponse(
                notification.getId(),
                getUserId(notification),
                getTemplateId(notification),
                notification.getRenderedTitle(),
                notification.getRenderedBody(),
                notification.getRenderedLink(),
                notification.getStatus(),
                notification.getAttempts(),
                notification.getLastError(),
                notification.getCreatedAt(),
                notification.getSentAt(),
                results
        );
    }

    // Raw-token notifications may have no user
    private static Long getUserId(Notification notification) {

        return notification.getUser() == null
                ? null
                : notification.getUser().getId();
    }

    // Custom messages may have no template
    private static Long getTemplateId(Notification notification) {

        return notification.getTemplate() == null
                ? null
                : notification.getTemplate().getId();
    }
}