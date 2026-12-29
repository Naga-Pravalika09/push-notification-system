package push_notification_system.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import push_notification_system.entity.Device;
import push_notification_system.entity.NotificationDelivery;
import push_notification_system.service.DeliveryProcessingService;

import static org.junit.jupiter.api.Assertions.*;
import static push_notification_system.enums.DevicePlatform.WEB;
import static push_notification_system.enums.NotificationStatus.FAILED;

class DeliveryCleanupIntegrationTest extends RepositoryTestSupport {
    @Autowired DeliveryProcessingService processor;

    @Test
    void removesExpiredDeviceAndPreservesFailedJob() {
        checkFailure("gone-browser", "UNREGISTERED", true);
    }

    @Test
    void keepsDeviceForInvalidPayload() {
        checkFailure("invalid-browser", "INVALID_ARGUMENT", false);
    }

    private void checkFailure(String token, String error, boolean removed) {
        var owner = user("cleanup");
        var device = devices.saveAndFlush(new Device(owner, token, WEB));
        var other = devices.saveAndFlush(new Device(owner, "healthy-browser", WEB));
        var parent = message(owner);
        var job = jobs.saveAndFlush(NotificationDelivery.forDevice(parent, device));

        // Make the job due regardless of clock differences.
        sql.update("UPDATE notification_delivery SET next_retry_at=NOW(6)-INTERVAL 1 MINUTE WHERE id=?",
                job.getId());
        reload();

        assertTrue(processor.processNextJob());
        reload();

        // Verify the persisted results after Hibernate flushes the changes.
        var result = jobs.findById(job.getId()).orElseThrow();
        assertEquals(FAILED, result.getStatus());
        assertEquals(error, result.getLastError());
        assertEquals(1, result.getAttempts());
        assertEquals(parent.getId(), result.getNotification().getId());
        assertEquals(FAILED, result.getNotification().getStatus());
        assertEquals(error, result.getNotification().getLastError());
        assertTrue(devices.existsById(other.getId()));
        assertEquals(!removed, devices.existsById(device.getId()));
        if (removed) {
            assertNull(result.getDevice());
        } else {
            assertEquals(device.getId(), result.getDevice().getId());
        }
    }
}
