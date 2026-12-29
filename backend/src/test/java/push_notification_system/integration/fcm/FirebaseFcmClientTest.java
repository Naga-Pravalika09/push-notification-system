package push_notification_system.integration.fcm;

import com.google.api.client.util.Data;
import com.google.firebase.ErrorCode;
import com.google.firebase.messaging.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import push_notification_system.dto.response.RenderedNotification;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FirebaseFcmClientTest {
    private final FirebaseMessaging sdk = mock(FirebaseMessaging.class);
    private final FirebaseFcmClient client = new FirebaseFcmClient(sdk);
    private final RenderedNotification content = new RenderedNotification("Order", "Shipped", null);

    // Inspect the SDK request without sending a push.
    private Map<String, Object> capture(RenderedNotification input) throws Exception {
        when(sdk.send(any(Message.class))).thenReturn("message-1");
        assertEquals("message-1", client.send("web-token", input));
        var captor = ArgumentCaptor.forClass(Message.class);
        verify(sdk).send(captor.capture());
        return Data.mapOf(captor.getValue());
    }

    @Test
    void sendsTitleAndBodyWithoutLink() throws Exception {
        var payload = capture(content);
        assertEquals("web-token", payload.get("token"));
        var notification = Data.mapOf(payload.get("notification"));
        assertEquals("Order", notification.get("title"));
        assertEquals("Shipped", notification.get("body"));
        assertNull(payload.get("webpush"));
        assertTrue(Data.mapOf(payload.get("data")).isEmpty());
    }

    @Test
    void includesLinkForBrowserAndForegroundHandler() throws Exception {
        String link = "https://example.com/orders/42";
        var payload = capture(new RenderedNotification("Order", "Shipped", link));
        assertEquals(link, Data.mapOf(payload.get("data")).get("linkUrl"));
        var web = Data.mapOf(payload.get("webpush"));
        assertEquals(link, Data.mapOf(web.get("fcm_options")).get("link"));
    }

    @ParameterizedTest
    @CsvSource({"UNAVAILABLE,true", "INTERNAL,true", "QUOTA_EXCEEDED,true",
            "INVALID_ARGUMENT,false", "UNREGISTERED,false", "SENDER_ID_MISMATCH,false",
            "THIRD_PARTY_AUTH_ERROR,false"})
    void prefersMessagingCode(MessagingErrorCode code, boolean retry) throws Exception {
        var failure = mock(FirebaseMessagingException.class);
        when(failure.getMessagingErrorCode()).thenReturn(code);
        when(failure.getErrorCode()).thenReturn(ErrorCode.UNKNOWN);
        checkFailure(failure, code.name(), retry);
    }

    @ParameterizedTest
    @CsvSource({"UNAVAILABLE,true", "INTERNAL,true", "DEADLINE_EXCEEDED,true",
            "RESOURCE_EXHAUSTED,true", "UNKNOWN,true", "PERMISSION_DENIED,false"})
    void fallsBackToGeneralCode(ErrorCode code, boolean retry) throws Exception {
        var failure = mock(FirebaseMessagingException.class);
        when(failure.getErrorCode()).thenReturn(code);
        checkFailure(failure, code.name(), retry);
    }

    @Test
    void handlesMissingCodes() throws Exception {
        checkFailure(mock(FirebaseMessagingException.class), "FCM_ERROR", false);
    }

    @Test
    void rejectsInvalidArguments() throws Exception {
        checkFailure(new IllegalArgumentException(), "INVALID_ARGUMENT", false);
    }

    private void checkFailure(Exception failure, String code, boolean retry) throws Exception {
        when(sdk.send(any(Message.class))).thenThrow(failure);
        var error = assertThrows(FcmDeliveryException.class, () -> client.send("web-token", content));
        assertEquals(code, error.getErrorCode());
        assertEquals(retry, error.isRetryable());
    }
}
