package push_notification_system.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.Map;

// Request sent by an external service
public record NotificationRequest(

        @NotNull(message = "User ID is required")
        @Positive(message = "User ID must be positive")
        Long userId,

        @NotBlank(message = "Template name is required")
        @Size(max = 100, message = "Template name is too long")
        String template,

        @Size(max = 50, message = "Too many variables")
        Map<
                @NotBlank
                @Size(max = 100)
                        String,

                @NotNull
                @Size(max = 2048)
                        String
                > variables

) {
}