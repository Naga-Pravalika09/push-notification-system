package push_notification_system.worker;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import push_notification_system.service.DeliveryProcessingService;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class NotificationWorkerTest {
    private final DeliveryProcessingService service = mock(DeliveryProcessingService.class);

    @ParameterizedTest
    @ValueSource(ints = {0, -1, 1001})
    void rejectsInvalidBatchSize(int size) {
        assertThrows(IllegalArgumentException.class, () -> new NotificationWorker(service, size));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 3, 1000})
    void respectsBatchLimit(int size) {
        when(service.processNextJob()).thenReturn(true);
        new NotificationWorker(service, size).processPendingNotifications();
        verify(service, times(size)).processNextJob();
    }

    @Test
    void stopsAtFirstEmptyPoll() {
        when(service.processNextJob()).thenReturn(true, false, true);
        new NotificationWorker(service, 5).processPendingNotifications();
        verify(service, times(2)).processNextJob();
    }

    @Test
    void stopsOnFailureAndRecoversAtNextPoll() {
        when(service.processNextJob()).thenThrow(new IllegalStateException()).thenReturn(true, false);
        var worker = new NotificationWorker(service, 5);
        worker.processPendingNotifications();
        verify(service).processNextJob();

        // Simulate the next scheduler tick.
        worker.processPendingNotifications();
        verify(service, times(3)).processNextJob();
    }
}
