package push_notification_system.mapper;

import org.junit.jupiter.api.Test;
import push_notification_system.dto.response.*;
import push_notification_system.entity.*;
import push_notification_system.enums.UserRole;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.util.ReflectionTestUtils.setField;
import static push_notification_system.enums.DevicePlatform.WEB;
import static push_notification_system.enums.NotificationStatus.*;

class ResponseMapperTest {
    private final Instant created = Instant.parse("2026-12-28T10:00:00Z");
    private final Instant updated = created.plusSeconds(60);
    private final AppUser user = new AppUser("Naga", "test@example.com", UserRole.USER);
    private final PushTemplate template = new PushTemplate("order", "Order {{id}}", "Sent", null);
    private final Device device = new Device(user, "private-token", WEB);

    ResponseMapperTest() {
        // Simulate IDs assigned by MySQL.
        setField(user, "id", 45L);
        setField(template, "id", 2L);
        setField(device, "id", 3L);
    }

    @Test
    void mapsDeviceWithoutRegistrationToken() {
        setField(device, "createdAt", created);
        setField(device, "lastSeenAt", updated);
        var response = DeviceMapper.toResponse(device);
        assertEquals(new DeviceResponse(3L, 45L, WEB, created, updated), response);
        assertFalse(response.toString().contains("private-token"));
    }

    @Test
    void preservesTemplatePlaceholdersAndLink() {
        template.update("order", "Order {{id}}", "Sent", "https://example.com/{{id}}");
        setField(template, "createdAt", created);
        setField(template, "updatedAt", updated);
        assertEquals(new PushTemplateResponse(2L, "order", "Order {{id}}", "Sent",
                "https://example.com/{{id}}", created, updated), PushTemplateMapper.toResponse(template));
    }

    @Test
    void mapsSubmissionAndRenderedHistory() {
        var n = new Notification(user, template, Map.of("id", "7"), "Order 7", "Sent", "/7");
        setField(n, "id", 12L);
        setField(n, "createdAt", created);
        assertEquals(new NotificationAcceptedResponse(12L, QUEUED), NotificationMapper.toAcceptedResponse(n));
        n.markSent(2);
        setField(n, "sentAt", updated);
        assertEquals(new NotificationResponse(12L, 45L, 2L, "Order 7", "Sent", "/7",
                SENT, 2, null, created, updated), NotificationMapper.toResponse(n));
    }

    @Test
    void preservesDeliveryOrderAndIndividualResults() {
        var n = new Notification(user, template, Map.of(), "Title", "Body", "/link");
        setField(n, "id", 11L);
        setField(n, "createdAt", created);
        n.markFailed("UNAVAILABLE", 2);
        var sent = NotificationDelivery.forDevice(n, device);
        sent.incrementAttempts();
        sent.markSent("message-1");
        setField(sent, "sentAt", updated);
        var failed = NotificationDelivery.forDevice(n, new Device(user, "other", WEB));
        setField(failed.getDevice(), "id", 4L);
        failed.incrementAttempts();
        failed.incrementAttempts();
        failed.markFailed("UNAVAILABLE");

        var results = List.of(
                new NotificationDeliveryResponse(3L, SENT, 1, "message-1", null, updated),
                new NotificationDeliveryResponse(4L, FAILED, 2, null, "UNAVAILABLE", null));
        var response = NotificationMapper.toDetailsResponse(n, List.of(sent, failed));
        assertEquals(new NotificationDetailsResponse(11L, 45L, 2L, "Title", "Body", "/link",
                FAILED, 2, "UNAVAILABLE", created, null, results), response);
        assertThrows(UnsupportedOperationException.class, () -> response.deliveries().clear());
    }

    @Test
    void handlesRawTokenWithoutUserTemplateOrDevice() {
        var n = new Notification(null, null, null, "Test", "Hi", null);
        var job = NotificationDelivery.forRawToken(n, "private-token");
        var response = NotificationMapper.toDetailsResponse(n, List.of(job));
        assertNull(response.userId());
        assertNull(response.templateId());
        assertEquals(List.of(new NotificationDeliveryResponse(null, QUEUED, 0, null, null, null)),
                response.deliveries());
        assertFalse(response.toString().contains("private-token"));
    }
}
