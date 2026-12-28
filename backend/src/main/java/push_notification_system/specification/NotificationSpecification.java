package push_notification_system.specification;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import push_notification_system.entity.Notification;
import push_notification_system.enums.NotificationStatus;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

// Build dynamic notification history filters
public final class NotificationSpecification {

    private NotificationSpecification() {
    }

    public static Specification<Notification> filter(
            Long userId,
            NotificationStatus status,
            Instant from,
            Instant toExclusive) {

        return (root, query, criteriaBuilder) -> {

            List<Predicate> predicates = new ArrayList<>();

            // Filter by recipient
            if (userId != null) {
                predicates.add(
                        criteriaBuilder.equal(
                                root.get("user").get("id"),
                                userId
                        )
                );
            }

            // Filter by notification status
            if (status != null) {
                predicates.add(
                        criteriaBuilder.equal(
                                root.get("status"),
                                status
                        )
                );
            }

            // Include the beginning of the selected date
            if (from != null) {
                predicates.add(
                        criteriaBuilder.greaterThanOrEqualTo(
                                root.<Instant>get("createdAt"),
                                from
                        )
                );
            }

            // Exclude the beginning of the following date
            if (toExclusive != null) {
                predicates.add(
                        criteriaBuilder.lessThan(
                                root.<Instant>get("createdAt"),
                                toExclusive
                        )
                );
            }

            return criteriaBuilder.and(
                    predicates.toArray(new Predicate[0])
            );
        };
    }
}