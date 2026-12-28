package push_notification_system.integration.fcm;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import push_notification_system.dto.response.RenderedNotification;

import java.util.UUID;

// Simulate Firebase responses during development and testing
@Component
@Profile({"dev", "test"})
@ConditionalOnProperty(
        name = "notification.fcm.mode",
        havingValue = "mock"
)
public class MockFcmClient implements FcmClient {

    @Override
    public String send(
            String token,
            RenderedNotification notification
    ) throws FcmDeliveryException {

        if (token == null || token.isBlank()) {
            throw new FcmDeliveryException(
                    "INVALID_ARGUMENT",
                    false
            );
        }

        // Simulate temporary Firebase failure
        if (token.startsWith("fail-")) {
            throw new FcmDeliveryException(
                    "UNAVAILABLE",
                    true
            );
        }

        // Simulate expired device registration
        if (token.startsWith("gone-")) {
            throw new FcmDeliveryException(
                    "UNREGISTERED",
                    false
            );
        }

        // Simulate invalid notification arguments
        if (token.startsWith("invalid-")) {
            throw new FcmDeliveryException(
                    "INVALID_ARGUMENT",
                    false
            );
        }

        // Simulate successful Firebase acceptance
        return "mock-message-" + UUID.randomUUID();
    }
}