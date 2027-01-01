package push_notification_system.integration.fcm;

import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.MessagingErrorCode;
import com.google.firebase.messaging.Notification;
import com.google.firebase.messaging.WebpushConfig;
import com.google.firebase.messaging.WebpushFcmOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import push_notification_system.dto.response.RenderedNotification;

// Adapt Firebase Admin SDK to the application delivery interface
@Component
@ConditionalOnProperty(
        name = "notification.fcm.mode",
        havingValue = "real"
)
public class FirebaseFcmClient implements FcmClient {

    private static final Logger log = LoggerFactory.getLogger(FirebaseFcmClient.class);
    private final FirebaseMessaging firebaseMessaging;

    public FirebaseFcmClient(
            FirebaseMessaging firebaseMessaging) {

        this.firebaseMessaging = firebaseMessaging;
    }

    @Override
    public String send(
            String token,
            RenderedNotification content
    ) throws FcmDeliveryException {

        try {

            Notification notification = Notification.builder()
                    .setTitle(content.title())
                    .setBody(content.body())
                    .build();

            Message.Builder message = Message.builder()
                    .setToken(token)
                    .setNotification(notification);

            // Attach the optional browser notification link
            if (content.linkUrl() != null) {

                WebpushConfig webpushConfig =
                        WebpushConfig.builder()
                                .setFcmOptions(
                                        WebpushFcmOptions.withLink(
                                                content.linkUrl()
                                        )
                                )
                                .build();

                message.setWebpushConfig(webpushConfig);

                message.putData(
                        "linkUrl",
                        content.linkUrl()
                );
            }

            return firebaseMessaging.send(message.build());

        } catch (FirebaseMessagingException ex) {
            // Identify the Firebase delivery failure.
            log.warn("FCM delivery rejected: providerCode={}, messagingCode={}",
                    ex.getErrorCode(), ex.getMessagingErrorCode());

            MessagingErrorCode code =
                    ex.getMessagingErrorCode();

            if (code == null) {

                String errorCode = ex.getErrorCode() == null
                        ? "FCM_ERROR"
                        : ex.getErrorCode().name();

                boolean retryable = switch (errorCode) {

                    case "UNAVAILABLE",
                         "INTERNAL",
                         "DEADLINE_EXCEEDED",
                         "RESOURCE_EXHAUSTED",
                         "UNKNOWN" -> true;

                    default -> false;
                };

                throw new FcmDeliveryException(
                        errorCode,
                        retryable
                );
            }

            // Retry temporary provider failures only
            boolean retryable = switch (code) {

                case UNAVAILABLE,
                     INTERNAL,
                     QUOTA_EXCEEDED -> true;

                default -> false;
            };

            throw new FcmDeliveryException(
                    code.name(),
                    retryable
            );

        } catch (IllegalArgumentException ex) {

            throw new FcmDeliveryException(
                    "INVALID_ARGUMENT",
                    false
            );
        }
    }
}