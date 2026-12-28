package push_notification_system.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// Shared request for creating and updating templates
public record PushTemplateRequest(

        @NotBlank(message = "Template name is required")
        @Size(max = 100, message = "Name cannot exceed 100 characters")
        @Pattern(
                regexp = "^[a-zA-Z0-9_-]+$",
                message = "Use letters, numbers, hyphens or underscores"
        )
        String name,

        @NotBlank(message = "Title is required")
        @Size(max = 500, message = "Template title is too long")
        String title,

        @NotBlank(message = "Body is required")
        @Size(max = 10000, message = "Template body is too long")
        String body,

        @Size(max = 2048, message = "Link URL is too long")
        String linkUrl

) {
}