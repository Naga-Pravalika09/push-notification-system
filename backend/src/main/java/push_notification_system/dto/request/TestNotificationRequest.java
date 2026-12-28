package push_notification_system.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.Map;

// Supports user or token targets and template or custom messages
public record TestNotificationRequest(

        @Positive(message = "User ID must be positive")
        Long userId,

        @Size(max = 2048, message = "Token is too long")
        @Pattern(
                regexp = "^[!-~]+$",
                message = "Invalid device token"
        )
        String token,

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
                > variables,

        @Size(max = 500, message = "Title is too long")
        String title,

        @Size(max = 10000, message = "Body is too long")
        String body,

        @Size(max = 2048, message = "Link is too long")
        String linkUrl

) {
}