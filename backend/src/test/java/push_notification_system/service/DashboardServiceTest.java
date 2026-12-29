package push_notification_system.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import push_notification_system.dto.response.DashboardResponse;
import push_notification_system.enums.NotificationStatus;
import push_notification_system.repository.NotificationRepository;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    @InjectMocks
    private DashboardService dashboardService;

    private Instant startToday;
    private Instant startTomorrow;
    private Instant startSevenDays;

    @BeforeEach
    void setUp() {

        LocalDate today = LocalDate.now(ZoneOffset.UTC);

        startToday = today
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant();

        startTomorrow = today
                .plusDays(1)
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant();

        startSevenDays = today
                .minusDays(6)
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant();
    }

    @Test
    @DisplayName("Return correct daily and seven-day statistics")
    void shouldReturnDashboardStatistics() {

        // Arrange repository responses.
        mockCount(
                NotificationStatus.SENT,
                startToday,
                50L
        );

        mockCount(
                NotificationStatus.FAILED,
                startToday,
                5L
        );

        mockCount(
                NotificationStatus.SENT,
                startSevenDays,
                350L
        );

        mockCount(
                NotificationStatus.FAILED,
                startSevenDays,
                35L
        );

        // Act on the real service.
        DashboardResponse result =
                dashboardService.getStatistics();

        // Assert the calculated response.
        assertAll(
                () -> assertEquals(50L, result.sentToday()),
                () -> assertEquals(5L, result.failedToday()),
                () -> assertEquals(
                        350L,
                        result.sentLastSevenDays()
                ),
                () -> assertEquals(
                        35L,
                        result.failedLastSevenDays()
                )
        );

        verifyCount(NotificationStatus.SENT, startToday);
        verifyCount(NotificationStatus.FAILED, startToday);
        verifyCount(NotificationStatus.SENT, startSevenDays);
        verifyCount(NotificationStatus.FAILED, startSevenDays);

        verifyNoMoreInteractions(notificationRepository);
    }

    @Test
    @DisplayName("Return zero counts for an empty database")
    void shouldReturnZeroStatistics() {

        DashboardResponse result =
                dashboardService.getStatistics();

        assertAll(
                () -> assertEquals(0L, result.sentToday()),
                () -> assertEquals(0L, result.failedToday()),
                () -> assertEquals(
                        0L,
                        result.sentLastSevenDays()
                ),
                () -> assertEquals(
                        0L,
                        result.failedLastSevenDays()
                )
        );

        verify(
                notificationRepository,
                times(4)
        ).countByStatusAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                any(NotificationStatus.class),
                any(Instant.class),
                any(Instant.class)
        );
    }

    @Test
    @DisplayName("Exclude queued notifications from dashboard counts")
    void shouldExcludeQueuedNotifications() {

        dashboardService.getStatistics();

        verify(
                notificationRepository,
                never()
        ).countByStatusAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                eq(NotificationStatus.QUEUED),
                any(Instant.class),
                any(Instant.class)
        );
    }

    @Test
    @DisplayName("Support large notification counts")
    void shouldHandleLargeNotificationCounts() {

        // Arrange all four dashboard statistics.
        mockCount(
                NotificationStatus.SENT,
                startToday,
                120000L
        );

        mockCount(
                NotificationStatus.FAILED,
                startToday,
                12000L
        );

        mockCount(
                NotificationStatus.SENT,
                startSevenDays,
                950000L
        );

        mockCount(
                NotificationStatus.FAILED,
                startSevenDays,
                95000L
        );

        // Execute the dashboard service.
        DashboardResponse result =
                dashboardService.getStatistics();

        // Verify all returned statistics.
        assertAll(
                () -> assertEquals(
                        120000L,
                        result.sentToday()
                ),
                () -> assertEquals(
                        12000L,
                        result.failedToday()
                ),
                () -> assertEquals(
                        950000L,
                        result.sentLastSevenDays()
                ),
                () -> assertEquals(
                        95000L,
                        result.failedLastSevenDays()
                )
        );
    }

    @Test
    @DisplayName("Propagate repository failures")
    void shouldPropagateRepositoryFailure() {

        when(notificationRepository
                .countByStatusAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                        NotificationStatus.SENT,
                        startToday,
                        startTomorrow
                ))
                .thenThrow(
                        new IllegalStateException(
                                "Database unavailable"
                        )
                );

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> dashboardService.getStatistics()
        );

        assertEquals(
                "Database unavailable",
                exception.getMessage()
        );
    }

    // Configure a simulated repository count.
    private void mockCount(
            NotificationStatus status,
            Instant start,
            long count) {

        when(notificationRepository
                .countByStatusAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                        status,
                        start,
                        startTomorrow
                ))
                .thenReturn(count);
    }

    // Verify the exact UTC boundaries used by the service.
    private void verifyCount(
            NotificationStatus status,
            Instant start) {

        verify(notificationRepository)
                .countByStatusAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                        status,
                        start,
                        startTomorrow
                );
    }
}