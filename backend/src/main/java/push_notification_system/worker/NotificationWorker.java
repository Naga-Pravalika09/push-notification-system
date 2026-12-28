package push_notification_system.worker;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import push_notification_system.service.DeliveryProcessingService;

// Poll MySQL for eligible notification delivery jobs
@Component
@ConditionalOnProperty(
        name = "notification.worker.enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class NotificationWorker {

    private static final Logger log =
            LoggerFactory.getLogger(NotificationWorker.class);

    private final DeliveryProcessingService processingService;
    private final int batchSize;

    public NotificationWorker(
            DeliveryProcessingService processingService,

            @Value("${notification.worker.batch-size:20}")
            int batchSize) {

        if (batchSize < 1 || batchSize > 1000) {
            throw new IllegalArgumentException(
                    "Worker batch size must be between 1 and 1000"
            );
        }

        this.processingService = processingService;
        this.batchSize = batchSize;
    }

    // Process a bounded batch after each polling interval
    @Scheduled(
            fixedDelayString =
                    "${notification.worker.poll-interval-ms:500}"
    )
    public void processPendingNotifications() {

        for (int i = 0; i < batchSize; i++) {

            try {

                boolean processed =
                        processingService.processNextJob();

                if (!processed) {
                    break;
                }

            } catch (RuntimeException ex) {

                // Avoid repeatedly processing a broken transaction
                log.error(
                        "Delivery transaction failed: {}",
                        ex.getClass().getSimpleName()
                );

                break;
            }
        }
    }
}