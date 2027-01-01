package push_notification_system.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.test.context.transaction.AfterTransaction;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import push_notification_system.entity.*;

import static org.junit.jupiter.api.Assertions.*;
import static push_notification_system.enums.DevicePlatform.WEB;
import static push_notification_system.enums.NotificationStatus.*;

class NotificationDeliveryRepositoryTest extends RepositoryTestSupport {
    @Autowired PlatformTransactionManager transactions;

    private NotificationDelivery queue(Notification n) {
        var job = jobs.saveAndFlush(NotificationDelivery.forRawToken(n, "test-token"));
        sql.update("UPDATE notification_delivery SET next_retry_at='2025-01-01' WHERE id=?", job.getId());
        return job;
    }

    @Test
    void ordersJobsAndCountsEachStatus() {
        var n = message(user("alice"));
        var first = queue(n);
        var second = queue(n);
        first.incrementAttempts();
        first.markSent("message-1");
        reload();
        var rows = jobs.findAllByNotification_IdOrderByIdAsc(n.getId());
        assertEquals(2, rows.size());
        assertEquals(first.getId(), rows.getFirst().getId());
        assertNull(rows.getFirst().getRawToken());
        assertEquals(1, jobs.countByNotification_IdAndStatus(n.getId(), SENT));
        assertEquals(1, jobs.countByNotification_IdAndStatus(n.getId(), QUEUED));
        assertEquals(second.getId(), jobs.findNextJobForUpdate().orElseThrow().getId());
    }

    @Test
    void skipsFutureAndFailedJobs() {
        var n = message(user("alice"));
        var future = queue(n);
        queue(n).markFailed("INVALID_ARGUMENT");
        reload();
        sql.update("UPDATE notification_delivery SET next_retry_at=NOW(6)+INTERVAL 1 DAY WHERE id=?",
                future.getId());
        assertTrue(jobs.findNextJobForUpdate().isEmpty());
    }

    @Test
    void breaksRetryTimeTiesById() {
        var n = message(user("alice"));
        var first = queue(n);
        queue(n);
        reload();
        assertEquals(first.getId(), jobs.findNextJobForUpdate().orElseThrow().getId());
    }

    @Test
    void preventsDuplicateJobsForOneDevice() {
        var a = user("alice");
        var n = message(a);
        var device = devices.saveAndFlush(new Device(a, "web", WEB));
        jobs.saveAndFlush(NotificationDelivery.forDevice(n, device));
        assertThrows(DataIntegrityViolationException.class,
                () -> jobs.saveAndFlush(NotificationDelivery.forDevice(n, device)));
    }

    @Test
    void deviceDeletionPreservesDeliveryHistory() {

        var a = user("alice");

        var n = message(a);

        var device = devices.saveAndFlush(
                new Device(a, "web", WEB)
        );

        var job = jobs.saveAndFlush(
                NotificationDelivery.forDevice(n, device)
        );

        Long deviceId = device.getId();
        Long deliveryId = job.getId();

        // Clear managed entities before deleting the device.
        reload();

        devices.deleteById(deviceId);

        // Reload the database state after deletion.
        reload();

        var savedDelivery = jobs.findById(deliveryId)
                .orElseThrow();

        assertFalse(devices.existsById(deviceId));
        assertNull(savedDelivery.getDevice());
        assertEquals(n.getId(), savedDelivery.getNotification().getId());
    }

    private Long[] committedIds;

    @Test
    void secondTransactionWaitsForWorkerLock() throws Exception {
        var independent = new TransactionTemplate(transactions);
        independent.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        independent.setTimeout(10);

        // Commit both jobs so both workers can see them before locking.
        committedIds = independent.execute(status -> {
            var first = queue(message(null));
            var second = queue(message(null));
            return new Long[]{first.getId(), second.getId(),
                    first.getNotification().getId(), second.getNotification().getId()};
        });

        assertEquals(1L, jobs.lockWorker());
        assertEquals(committedIds[0], jobs.findNextJobForUpdate().orElseThrow().getId());
        var entered = new java.util.concurrent.CountDownLatch(1);
        var pool = java.util.concurrent.Executors.newSingleThreadExecutor();
        try {
            var contender = pool.submit(() -> independent.execute(status -> {
                entered.countDown();
                return jobs.lockWorker();
            }));
            assertTrue(entered.await(5, java.util.concurrent.TimeUnit.SECONDS));
            assertThrows(java.util.concurrent.TimeoutException.class,
                    () -> contender.get(300, java.util.concurrent.TimeUnit.MILLISECONDS));
            org.springframework.test.context.transaction.TestTransaction.end();
            assertEquals(1L, contender.get(10, java.util.concurrent.TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }
    }

    @AfterTransaction
    void removeCommittedFixtures() {
        if (committedIds == null) return;
        // Clean up only the two fixtures after the first worker releases its locks.
        sql.update("DELETE FROM notification_delivery WHERE id IN (?,?)", committedIds[0], committedIds[1]);
        sql.update("DELETE FROM notification WHERE id IN (?,?)", committedIds[2], committedIds[3]);
    }
}
