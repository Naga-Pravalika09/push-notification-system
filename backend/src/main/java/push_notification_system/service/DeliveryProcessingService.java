package push_notification_system.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import push_notification_system.dto.response.RenderedNotification;
import push_notification_system.entity.Device;
import push_notification_system.entity.Notification;
import push_notification_system.entity.NotificationDelivery;
import push_notification_system.enums.NotificationStatus;
import push_notification_system.integration.fcm.FcmClient;
import push_notification_system.integration.fcm.FcmDeliveryException;
import push_notification_system.repository.DeviceRepository;
import push_notification_system.repository.NotificationDeliveryRepository;

import java.util.List;
import java.util.Objects;

@Service
public class DeliveryProcessingService {

    private final NotificationDeliveryRepository deliveryRepository;
    private final DeviceRepository deviceRepository;
    private final FcmClient fcmClient;
    private final RetryService retryService;

    public DeliveryProcessingService(
            NotificationDeliveryRepository deliveryRepository,
            DeviceRepository deviceRepository,
            FcmClient fcmClient,
            RetryService retryService) {

        this.deliveryRepository = deliveryRepository;
        this.deviceRepository = deviceRepository;
        this.fcmClient = fcmClient;
        this.retryService = retryService;
    }

    // Claim and process one eligible job per transaction
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public boolean processNextJob() {

        // Acquire before reading any jobs; the lock spans provider acceptance and parent aggregation.
        deliveryRepository.lockWorker();

        NotificationDelivery delivery = deliveryRepository
                .findNextJobForUpdate()
                .orElse(null);

        if (delivery == null) {
            return false;
        }

        Notification notification = delivery.getNotification();

        String token = resolveToken(delivery);

        // A device may have been removed after submission
        if (token == null || token.isBlank()) {

            delivery.markFailed("DEVICE_REMOVED");

            saveAndUpdateNotification(
                    delivery,
                    notification
            );

            return true;
        }

        RenderedNotification content =
                new RenderedNotification(
                        notification.getRenderedTitle(),
                        notification.getRenderedBody(),
                        notification.getRenderedLink()
                );

        delivery.incrementAttempts();

        try {

            String messageId = fcmClient.send(
                    token,
                    content
            );

            delivery.markSent(messageId);

        } catch (FcmDeliveryException ex) {

            handleFailure(delivery, ex);

        } catch (RuntimeException ex) {

            // Bound unexpected provider failures
            handleFailure(
                    delivery,
                    new FcmDeliveryException(
                            "UNEXPECTED_PROVIDER_ERROR",
                            true
                    )
            );
        }

        saveAndUpdateNotification(
                delivery,
                notification
        );

        return true;
    }

    // Resolve a registered device or temporary test token
    private String resolveToken(NotificationDelivery delivery) {

        Device device = delivery.getDevice();

        if (device != null) {
            return device.getToken();
        }

        return delivery.getRawToken();
    }

    // Classify failures and schedule eligible retries
    private void handleFailure(
            NotificationDelivery delivery,
            FcmDeliveryException exception) {

        String errorCode = exception.getErrorCode();

        if (exception.isRetryable()
                && retryService.canRetry(delivery.getAttempts())) {

            delivery.scheduleRetry(
                    errorCode,
                    retryService.calculateNextRetry(
                            delivery.getAttempts(),
                            errorCode
                    )
            );

            return;
        }

        delivery.markFailed(errorCode);

        // Remove registrations confirmed invalid by Firebase
        if ("UNREGISTERED".equals(errorCode)
                && delivery.getDevice() != null) {

            Device invalidDevice = delivery.getDevice();

            deliveryRepository.saveAndFlush(delivery);

            deviceRepository.delete(invalidDevice);
            deviceRepository.flush();
        }
    }

    // Persist the individual result before aggregation
    private void saveAndUpdateNotification(
            NotificationDelivery delivery,
            Notification notification) {

        deliveryRepository.flush();

        List<NotificationDelivery> deliveries =
                deliveryRepository
                        .findAllByNotification_IdOrderByIdAsc(
                                notification.getId()
                        );

        int maximumAttempts = deliveries.stream()
                .mapToInt(NotificationDelivery::getAttempts)
                .max()
                .orElse(0);

        boolean hasPending = deliveries.stream()
                .anyMatch(job ->
                        job.getStatus() == NotificationStatus.QUEUED
                );

        boolean hasFailed = deliveries.stream()
                .anyMatch(job ->
                        job.getStatus() == NotificationStatus.FAILED
                );

        String lastError = deliveries.stream()
                .map(NotificationDelivery::getLastError)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);

        // Keep the parent queued until all devices finish
        if (hasPending) {

            notification.markQueued(
                    maximumAttempts,
                    lastError
            );

        } else if (hasFailed) {

            notification.markFailed(
                    lastError == null
                            ? "DELIVERY_FAILED"
                            : lastError,
                    maximumAttempts
            );

        } else {

            notification.markSent(maximumAttempts);
        }
    }
}