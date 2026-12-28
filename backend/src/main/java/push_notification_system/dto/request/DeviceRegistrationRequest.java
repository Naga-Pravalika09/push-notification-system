package push_notification_system.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import push_notification_system.enums.DevicePlatform;

// Validates device registration details
public record DeviceRegistrationRequest(

        @NotBlank(message = "Device token is required")
        @Size(max = 2048, message = "Token exceeds 2048 characters")
        @Pattern(
                regexp = "^[!-~]+$",
                message = "Token must contain printable ASCII without spaces"
        )
        String token,

        @NotNull(message = "Platform is required")
        DevicePlatform platform

) {
}