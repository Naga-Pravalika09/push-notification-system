package push_notification_system.dto.response;

import java.time.Instant;
import java.util.Map;

// Common JSON structure for API errors
public record ApiErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> fieldErrors
) {
}