package push_notification_system.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import push_notification_system.entity.Notification;
import push_notification_system.enums.NotificationStatus;

import java.time.Instant;
import java.util.Optional;

public interface NotificationRepository
        extends JpaRepository<Notification, Long>,
        JpaSpecificationExecutor<Notification> {

    long countByStatusAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
            NotificationStatus status,
            Instant start,
            Instant end
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT n
            FROM Notification n
            WHERE n.id = :id
            """)
    Optional<Notification> findByIdForUpdate(
            @Param("id") Long id
    );
}