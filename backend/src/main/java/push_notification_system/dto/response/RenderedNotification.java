package push_notification_system.dto.response;

// Immutable notification content after variable substitution
public record RenderedNotification(
        String title,
        String body,
        String linkUrl
) {
}