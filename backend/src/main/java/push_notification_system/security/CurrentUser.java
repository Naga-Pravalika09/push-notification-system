package push_notification_system.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

// Retrieve the authenticated application user's ID
@Component
public class CurrentUser {

    public Long getUserId() {

        Authentication authentication =
                SecurityContextHolder.getContext()
                        .getAuthentication();

        if (!(authentication instanceof JwtAuthenticationToken jwt)) {
            throw new AccessDeniedException(
                    "Authenticated user required"
            );
        }

        String subject = jwt.getToken().getSubject();

        try {
            long userId = Long.parseLong(subject);

            if (userId <= 0) {
                throw new AccessDeniedException(
                        "Invalid user identity"
                );
            }

            return userId;

        } catch (NumberFormatException ex) {
            throw new AccessDeniedException(
                    "Invalid user identity"
            );
        }
    }
}