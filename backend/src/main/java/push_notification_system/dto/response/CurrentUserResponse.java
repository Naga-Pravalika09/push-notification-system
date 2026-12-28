package push_notification_system.dto.response;

import push_notification_system.enums.UserRole;

// Return the authenticated user's application profile.
public record CurrentUserResponse(
        Long id,
        String name,
        String email,
        UserRole role
) {
}