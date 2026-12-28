package push_notification_system.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import push_notification_system.dto.response.DashboardResponse;
import push_notification_system.enums.NotificationStatus;
import push_notification_system.repository.NotificationRepository;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

@Service
public class DashboardService {

    private final NotificationRepository notificationRepository;

    public DashboardService(
            NotificationRepository notificationRepository) {

        this.notificationRepository = notificationRepository;
    }

    // Calculate dashboard statistics using UTC calendar dates
    @Transactional(readOnly = true)
    public DashboardResponse getStatistics() {

        LocalDate today = LocalDate.now(ZoneOffset.UTC);

        Instant startToday = today
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant();

        Instant startTomorrow = today
                .plusDays(1)
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant();

        Instant startSevenDays = today
                .minusDays(6)
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant();

        long sentToday = countNotifications(
                NotificationStatus.SENT,
                startToday,
                startTomorrow
        );

        long failedToday = countNotifications(
                NotificationStatus.FAILED,
                startToday,
                startTomorrow
        );

        long sentLastSevenDays = countNotifications(
                NotificationStatus.SENT,
                startSevenDays,
                startTomorrow
        );

        long failedLastSevenDays = countNotifications(
                NotificationStatus.FAILED,
                startSevenDays,
                startTomorrow
        );

        return new DashboardResponse(
                sentToday,
                failedToday,
                sentLastSevenDays,
                failedLastSevenDays
        );
    }

    // Count matching notifications within a date range
    private long countNotifications(
            NotificationStatus status,
            Instant start,
            Instant end) {

        return notificationRepository
                .countByStatusAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                        status,
                        start,
                        end
                );
    }
}