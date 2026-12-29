package push_notification_system.integration.fcm;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import push_notification_system.dto.response.RenderedNotification;

import static org.junit.jupiter.api.Assertions.*;

class MockFcmClientTest {
    private final MockFcmClient client = new MockFcmClient();
    private final RenderedNotification content = new RenderedNotification("Order", "Shipped", null);

    @Test
    void generatesDistinctMessageIds() throws Exception {
        String first = client.send("web", content);
        String second = client.send("web", content);
        assertTrue(first.startsWith("mock-message-"));
        assertNotEquals(first, second);
    }

    // Keep simulated failure codes consistent with the integration tests.
    @ParameterizedTest
    @CsvSource({",INVALID_ARGUMENT,false", "'',INVALID_ARGUMENT,false", "' ',INVALID_ARGUMENT,false",
            "fail-web,UNAVAILABLE,true", "gone-web,UNREGISTERED,false",
            "invalid-web,INVALID_ARGUMENT,false"})
    void classifiesToken(String token, String code, boolean retry) {
        var error = assertThrows(FcmDeliveryException.class, () -> client.send(token, content));
        assertEquals(code, error.getErrorCode());
        assertEquals(retry, error.isRetryable());
    }
}
