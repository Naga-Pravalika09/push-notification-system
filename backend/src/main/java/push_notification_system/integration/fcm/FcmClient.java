package push_notification_system.integration.fcm;

import push_notification_system.dto.response.RenderedNotification;

// Common contract for mock and real Firebase delivery
public interface FcmClient {

    String send(
            String token,
            RenderedNotification notification
    ) throws FcmDeliveryException;
}