package push_notification_system.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import push_notification_system.entity.NotificationDelivery;
import push_notification_system.enums.NotificationStatus;

import java.util.List;
import java.util.Optional;

public interface NotificationDeliveryRepository
        extends JpaRepository<NotificationDelivery, Long> {

    List<NotificationDelivery>
    findAllByNotification_IdOrderByIdAsc(
            Long notificationId
    );

    long countByNotification_IdAndStatus(
            Long notificationId,
            NotificationStatus status
    );

    @Query(
            value = """
            SELECT d.*
            FROM notification_delivery d
            INNER JOIN notification n
                ON n.id = d.notification_id
            WHERE d.status = 'QUEUED'
              AND d.next_retry_at <= CURRENT_TIMESTAMP(6)
            ORDER BY d.next_retry_at ASC, d.id ASC
            LIMIT 1
            FOR UPDATE SKIP LOCKED
            """,
            nativeQuery = true
    )
    Optional<NotificationDelivery> findNextJobForUpdate();
}