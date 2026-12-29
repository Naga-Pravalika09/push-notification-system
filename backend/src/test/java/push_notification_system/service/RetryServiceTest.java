package push_notification_system.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class RetryServiceTest {

    private RetryService retryService;

    @BeforeEach
    void setUp() {
        retryService = new RetryService(3, 10);
    }

    @Test
    @DisplayName("Allow retry after the first failed attempt")
    void shouldAllowFirstRetry() {

        assertTrue(retryService.canRetry(1));
    }

    @Test
    @DisplayName("Allow retry after the second failed attempt")
    void shouldAllowSecondRetry() {

        assertTrue(retryService.canRetry(2));
    }

    @Test
    @DisplayName("Stop retrying at the maximum attempt count")
    void shouldStopAtMaximumAttempts() {

        assertFalse(retryService.canRetry(3));
    }

    @Test
    @DisplayName("Reject retries beyond the configured limit")
    void shouldRejectExcessAttempts() {

        assertFalse(retryService.canRetry(4));
    }

    @Test
    @DisplayName("First retry uses a ten-second base delay")
    void shouldCalculateFirstRetryDelay() {

        assertRetryWindow(1, "UNAVAILABLE", 10);
    }

    @Test
    @DisplayName("Second retry doubles the base delay")
    void shouldCalculateSecondRetryDelay() {

        assertRetryWindow(2, "UNAVAILABLE", 20);
    }

    @Test
    @DisplayName("Third retry calculation doubles the delay again")
    void shouldCalculateThirdRetryDelay() {

        assertRetryWindow(3, "INTERNAL", 40);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "QUOTA_EXCEEDED",
            "RESOURCE_EXHAUSTED"
    })
    @DisplayName("Quota errors wait at least sixty seconds")
    void shouldRespectQuotaDelay(String errorCode) {

        assertRetryWindow(1, errorCode, 60);
    }

    @Test
    @DisplayName("Cap the exponential delay before jitter")
    void shouldLimitMaximumDelay() {

        assertRetryWindow(20, "UNAVAILABLE", 3600);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, 21, 100})
    @DisplayName("Reject invalid maximum attempt configuration")
    void shouldRejectInvalidMaximumAttempts(int attempts) {

        assertThrows(
                IllegalArgumentException.class,
                () -> new RetryService(attempts, 10)
        );
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1, 3601, 5000})
    @DisplayName("Reject invalid retry delay configuration")
    void shouldRejectInvalidBaseDelay(long delay) {

        assertThrows(
                IllegalArgumentException.class,
                () -> new RetryService(3, delay)
        );
    }

    @Test
    @DisplayName("Accept minimum configuration values")
    void shouldAcceptMinimumConfiguration() {

        RetryService service = new RetryService(1, 1);

        assertTrue(service.canRetry(0));
        assertFalse(service.canRetry(1));
    }

    @Test
    @DisplayName("Accept maximum configuration values")
    void shouldAcceptMaximumConfiguration() {

        RetryService service = new RetryService(20, 3600);

        assertTrue(service.canRetry(19));
        assertFalse(service.canRetry(20));
    }

    // Verify timing boundaries without waiting for real retries.
    private void assertRetryWindow(
            int attempts,
            String errorCode,
            long expectedDelay) {

        Instant before = Instant.now();

        Instant nextRetry = retryService.calculateNextRetry(
                attempts,
                errorCode
        );

        Instant after = Instant.now();

        assertAll(
                () -> assertFalse(
                        nextRetry.isBefore(
                                before.plusSeconds(expectedDelay)
                        )
                ),

                () -> assertFalse(
                        nextRetry.isAfter(
                                after.plusSeconds(expectedDelay + 2)
                        )
                )
        );
    }
}