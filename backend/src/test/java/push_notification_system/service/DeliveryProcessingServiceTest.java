package push_notification_system.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import push_notification_system.dto.response.RenderedNotification;
import push_notification_system.entity.*;
import push_notification_system.enums.DevicePlatform;
import push_notification_system.integration.fcm.FcmClient;
import push_notification_system.integration.fcm.FcmDeliveryException;
import push_notification_system.repository.DeviceRepository;
import push_notification_system.repository.NotificationDeliveryRepository;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static push_notification_system.enums.NotificationStatus.*;

@ExtendWith(MockitoExtension.class)
class DeliveryProcessingServiceTest {
    @Mock NotificationDeliveryRepository jobs;
    @Mock DeviceRepository devices;
    @Mock FcmClient fcm;
    @Mock RetryService retries;
    @InjectMocks DeliveryProcessingService service;

    private final Notification parent = new Notification(
            null, null, Map.of(), "Order", "Shipped", "https://example.com/order");
    private final RenderedNotification content = new RenderedNotification(
            "Order", "Shipped", "https://example.com/order");
    private final NotificationDelivery job = NotificationDelivery.forRawToken(parent, "token");

    // Simulate a persisted notification and its delivery rows.
    private void prepare(NotificationDelivery next, NotificationDelivery... siblings) {
        ReflectionTestUtils.setField(parent, "id", 12L);
        var rows = new java.util.ArrayList<NotificationDelivery>();
        rows.add(next);
        rows.addAll(List.of(siblings));
        when(jobs.findNextJobForUpdate()).thenReturn(Optional.of(next));
        when(jobs.findAllByNotification_IdOrderByIdAsc(12L)).thenReturn(rows);
    }

    @Test
    void stopsWhenQueueIsEmpty() {
        when(jobs.findNextJobForUpdate()).thenReturn(Optional.empty());
        assertFalse(service.processNextJob());
        verifyNoInteractions(fcm, retries, devices);
        verify(jobs, never()).flush();
        var order = inOrder(jobs);
        order.verify(jobs).lockWorker();
        order.verify(jobs).findNextJobForUpdate();
    }

    @Test
    void recordsProviderAcceptanceAndClearsRawToken() throws Exception {
        prepare(job);
        when(fcm.send("token", content)).thenReturn("message-1");

        assertTrue(service.processNextJob());
        verify(fcm).send("token", content);
        assertEquals(SENT, job.getStatus());
        assertEquals("message-1", job.getFcmMessageId());
        assertNotNull(job.getSentAt());
        assertNull(job.getRawToken());
        assertEquals(1, job.getAttempts());
        assertEquals(SENT, parent.getStatus());
        assertEquals(1, parent.getAttempts());
        assertNotNull(parent.getSentAt());
        verifyNoInteractions(retries, devices);
    }

    @Test
    void keepsRawTokenForScheduledRetry() throws Exception {
        prepare(job);
        Instant next = Instant.parse("2030-01-01T00:00:00Z");
        when(fcm.send("token", content)).thenThrow(new FcmDeliveryException("UNAVAILABLE", true));
        when(retries.canRetry(1)).thenReturn(true);
        when(retries.calculateNextRetry(1, "UNAVAILABLE")).thenReturn(next);

        assertTrue(service.processNextJob());
        assertEquals(QUEUED, job.getStatus());
        assertEquals("token", job.getRawToken());
        assertEquals(next, job.getNextRetryAt());
        assertEquals("UNAVAILABLE", job.getLastError());
        assertEquals(QUEUED, parent.getStatus());
        assertEquals("UNAVAILABLE", parent.getLastError());
        assertEquals(1, parent.getAttempts());
        assertNull(job.getSentAt());
    }

    @Test
    void failsAfterFinalAttempt() throws Exception {
        prepare(job);
        job.incrementAttempts();
        job.incrementAttempts();
        when(fcm.send("token", content)).thenThrow(new FcmDeliveryException("UNAVAILABLE", true));
        when(retries.canRetry(3)).thenReturn(false);

        assertTrue(service.processNextJob());
        verify(retries).canRetry(3);
        verifyNoMoreInteractions(retries);
        assertEquals(FAILED, job.getStatus());
        assertNull(job.getRawToken());
        assertEquals(FAILED, parent.getStatus());
        assertEquals(3, parent.getAttempts());
        assertEquals("UNAVAILABLE", parent.getLastError());
    }

    @Test
    void deletesOnlyTheUnregisteredDevice() throws Exception {
        var device = new Device(mock(AppUser.class), "expired", DevicePlatform.WEB);
        var registered = NotificationDelivery.forDevice(parent, device);
        prepare(registered);
        when(fcm.send("expired", content)).thenThrow(new FcmDeliveryException("UNREGISTERED", false));

        assertTrue(service.processNextJob());
        assertEquals(FAILED, registered.getStatus());
        assertEquals("UNREGISTERED", parent.getLastError());
        var order = inOrder(jobs, devices);
        order.verify(jobs).saveAndFlush(registered);
        order.verify(devices).delete(device);
        order.verify(devices).flush();
        verifyNoInteractions(retries);
    }

    @Test
    void keepsDeviceForInvalidPayload() throws Exception {
        var device = new Device(mock(AppUser.class), "web", DevicePlatform.WEB);
        var registered = NotificationDelivery.forDevice(parent, device);
        prepare(registered);
        when(fcm.send("web", content)).thenThrow(new FcmDeliveryException("INVALID_ARGUMENT", false));

        assertTrue(service.processNextJob());
        assertEquals(FAILED, parent.getStatus());
        assertEquals("INVALID_ARGUMENT", parent.getLastError());
        verifyNoInteractions(devices, retries);
    }

    @Test
    void skipsFirebaseWhenDeviceWasRemoved() {
        var removed = NotificationDelivery.forDevice(parent, mock(Device.class));
        ReflectionTestUtils.setField(removed, "device", null);
        prepare(removed);

        assertTrue(service.processNextJob());
        assertEquals("DEVICE_REMOVED", removed.getLastError());
        assertEquals(0, removed.getAttempts());
        assertEquals(FAILED, parent.getStatus());
        verifyNoInteractions(fcm, retries);
    }

    @Test
    void boundsUnexpectedProviderErrors() throws Exception {
        prepare(job);
        when(fcm.send("token", content)).thenThrow(new IllegalStateException("Provider failed"));
        when(retries.canRetry(1)).thenReturn(false);

        assertTrue(service.processNextJob());
        verify(retries).canRetry(1);
        assertEquals(FAILED, parent.getStatus());
        assertEquals("UNEXPECTED_PROVIDER_ERROR", parent.getLastError());
    }

    @Test
    void pendingJobTakesPriorityOverFailure() throws Exception {
        var pending = NotificationDelivery.forRawToken(parent, "second");
        prepare(job, pending);
        when(fcm.send("token", content)).thenThrow(new FcmDeliveryException("INVALID_ARGUMENT", false));

        assertTrue(service.processNextJob());
        assertEquals(FAILED, job.getStatus());
        assertEquals(QUEUED, parent.getStatus());
        assertEquals("INVALID_ARGUMENT", parent.getLastError());
    }

    @Test
    void preservesEarlierFailureAndHighestAttemptCount() throws Exception {
        var failed = NotificationDelivery.forRawToken(parent, "second");
        failed.incrementAttempts();
        failed.incrementAttempts();
        failed.markFailed("UNAVAILABLE");
        prepare(job, failed);
        when(fcm.send("token", content)).thenReturn("message-2");

        assertTrue(service.processNextJob());
        assertEquals(SENT, job.getStatus());
        assertEquals(FAILED, parent.getStatus());
        assertEquals("UNAVAILABLE", parent.getLastError());
        assertEquals(2, parent.getAttempts());
    }
}
