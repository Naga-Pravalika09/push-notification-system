package push_notification_system.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import push_notification_system.dto.request.NotificationRequest;
import push_notification_system.dto.request.TestNotificationRequest;
import push_notification_system.dto.response.RenderedNotification;
import push_notification_system.entity.*;
import push_notification_system.enums.DevicePlatform;
import push_notification_system.exception.BadRequestException;
import push_notification_system.exception.ResourceNotFoundException;
import push_notification_system.repository.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static push_notification_system.enums.NotificationStatus.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {
    @Mock NotificationRepository notifications;
    @Mock NotificationDeliveryRepository jobs;
    @Mock AppUserRepository users;
    @Mock DeviceRepository devices;
    @Mock PushTemplateRepository templates;
    @Mock TemplateRenderer renderer;
    @Mock AppUser user;
    @InjectMocks NotificationService service;
    @Captor ArgumentCaptor<List<NotificationDelivery>> batch;
    @Captor ArgumentCaptor<Notification> saved;

    private final Map<String, String> vars = Map.of("name", "Naga");
    private final NotificationRequest request = new NotificationRequest(45L, "welcome", vars);
    private final RenderedNotification content = new RenderedNotification("Hello Naga", "Welcome", null);

    // Only successful submissions reach persistence.
    private void prepareTrigger(List<Device> targets) {
        var template = new PushTemplate("welcome", "Hello {{name}}", "Welcome", null);
        when(users.findById(45L)).thenReturn(Optional.of(user));
        when(user.getId()).thenReturn(45L);
        when(templates.findByNameAndDeletedFalse("welcome")).thenReturn(Optional.of(template));
        when(renderer.render("Hello {{name}}", "Welcome", null, vars)).thenReturn(content);
        when(notifications.save(any(Notification.class))).thenAnswer(i -> i.getArgument(0));
        when(devices.findAllByUser_Id(45L)).thenReturn(targets);
    }

    @Test
    void queuesOneJobPerDeviceForTheSameNotification() {
        var first = new Device(user, "first", DevicePlatform.WEB);
        var second = new Device(user, "second", DevicePlatform.WEB);
        prepareTrigger(List.of(first, second));

        assertEquals(QUEUED, service.trigger(request).status());

        verify(notifications).save(saved.capture());
        verify(jobs).saveAll(batch.capture());
        var targets = batch.getValue();
        assertEquals(List.of(first, second), targets.stream().map(NotificationDelivery::getDevice).toList());
        assertEquals("Hello Naga", saved.getValue().getRenderedTitle());
        assertEquals("Welcome", saved.getValue().getRenderedBody());
        assertEquals(vars, saved.getValue().getVariables());
        for (var job : targets) {
            assertSame(saved.getValue(), job.getNotification());
            assertEquals(QUEUED, job.getStatus());
            assertEquals(0, job.getAttempts());
            assertNull(job.getRawToken());
        }
    }

    @Test
    void preservesFailureInHistoryWhenUserHasNoDevices() {
        prepareTrigger(List.of());
        assertEquals(FAILED, service.trigger(request).status());
        verify(notifications).save(saved.capture());
        assertEquals("No registered devices found for this user", saved.getValue().getLastError());
        assertEquals(0, saved.getValue().getAttempts());
        verifyNoInteractions(jobs);
    }

    @Test
    void rejectsMissingUserBeforeTemplateLookup() {
        when(users.findById(45L)).thenReturn(Optional.empty());
        var error = assertThrows(ResourceNotFoundException.class, () -> service.trigger(request));
        assertEquals("User not found", error.getMessage());
        verifyNoInteractions(templates, renderer, notifications, jobs);
    }

    @Test
    void rejectsMissingOrDeletedTemplate() {
        when(users.findById(45L)).thenReturn(Optional.of(user));
        when(templates.findByNameAndDeletedFalse("welcome")).thenReturn(Optional.empty());
        var error = assertThrows(ResourceNotFoundException.class, () -> service.trigger(request));
        assertEquals("Template not found", error.getMessage());
        verifyNoInteractions(renderer, notifications, jobs);
    }

    @Test
    void sendsCustomTestToOneRawToken() {
        var input = new TestNotificationRequest(null, "token", null, vars, "Hello {{name}}", "Welcome", null);
        when(renderer.render("Hello {{name}}", "Welcome", null, vars)).thenReturn(content);
        when(notifications.save(any(Notification.class))).thenAnswer(i -> i.getArgument(0));

        assertEquals(QUEUED, service.sendTest(input).status());
        var job = ArgumentCaptor.forClass(NotificationDelivery.class);
        verify(jobs).save(job.capture());
        assertEquals("token", job.getValue().getRawToken());
        assertNull(job.getValue().getDevice());
        assertEquals("Hello Naga", job.getValue().getNotification().getRenderedTitle());
        verifyNoInteractions(users, devices, templates);
    }

    @ParameterizedTest
    @CsvSource({
            "45, token, , Title, Body, Invalid notification target",
            ", , , Title, Body, Invalid notification target",
            "45, , ' ', , , Invalid template",
            "45, , welcome, Title, , Invalid message source",
            "45, , welcome, , Body, Invalid message source",
            "45, , , , Body, Invalid custom notification",
            "45, , , ' ', Body, Invalid custom notification",
            "45, , , Title, , Invalid custom notification",
            "45, , , Title, ' ', Invalid custom notification"
    })
    void rejectsInvalidTestRequests(Long id, String token, String template,
                                    String title, String body, String message) {
        var input = new TestNotificationRequest(id, token, template, vars, title, body, null);
        var error = assertThrows(BadRequestException.class, () -> service.sendTest(input));
        assertEquals(message, error.getMessage());
        verifyNoInteractions(users, devices, templates, renderer, notifications, jobs);
    }

    @ParameterizedTest
    @CsvSource({
            "0, , , 0, 10",
            "45, 2026-12-29, 2026-12-28, 0, 10",
            "45, 1969-12-31, , 0, 10",
            "45, 2039-01-01, , 0, 10",
            "45, , 1969-12-31, 0, 10",
            "45, , 2039-01-01, 0, 10",
            "45, , , -1, 10",
            "45, , , 1000001, 10",
            "45, , , 0, 0",
            "45, , , 0, 101"
    })
    void rejectsInvalidHistoryFilters(Long id, LocalDate from, LocalDate to, int page, int size) {
        assertThrows(BadRequestException.class,
                () -> service.getHistory(id, null, from, to, page, size));
        verifyNoInteractions(notifications);
    }

    @Test
    void missingNotificationSkipsDeliveryLookup() {
        when(notifications.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.getById(99L));
        verifyNoInteractions(jobs);
    }
}
