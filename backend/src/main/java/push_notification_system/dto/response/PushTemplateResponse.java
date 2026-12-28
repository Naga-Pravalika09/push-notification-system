package push_notification_system.dto.response;

import java.time.Instant;

// Returns active template details
public record PushTemplateResponse(
        Long id,
        String name,
        String title,
        String body,
        String linkUrl,
        Instant createdAt,
        Instant updatedAt
) {
}