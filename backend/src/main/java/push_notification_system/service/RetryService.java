package push_notification_system.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.concurrent.ThreadLocalRandom;

// Calculate bounded exponential retry delays
@Service
public class RetryService {

    private final int maxAttempts;
    private final long baseDelaySeconds;

    public RetryService(

            @Value("${notification.worker.max-attempts:3}")
            int maxAttempts,

            @Value("${notification.worker.retry-base-delay-seconds:10}")
            long baseDelaySeconds) {

        if (maxAttempts < 1 || maxAttempts > 20) {
            throw new IllegalArgumentException(
                    "Maximum attempts must be between 1 and 20"
            );
        }

        if (baseDelaySeconds < 1 || baseDelaySeconds > 3600) {
            throw new IllegalArgumentException(
                    "Retry delay must be between 1 and 3600 seconds"
            );
        }

        this.maxAttempts = maxAttempts;
        this.baseDelaySeconds = baseDelaySeconds;
    }

    // Check whether another delivery attempt is allowed
    public boolean canRetry(int attempts) {

        return attempts < maxAttempts;
    }

    // Increase the delay after each failed attempt
    public Instant calculateNextRetry(
            int attempts,
            String errorCode) {

        int exponent = Math.max(
                0,
                Math.min(attempts - 1, 19)
        );

        long delay = Math.min(
                baseDelaySeconds * (1L << exponent),
                3600L
        );

        // Respect a minimum delay for quota-related failures
        if ("QUOTA_EXCEEDED".equals(errorCode)
                || "RESOURCE_EXHAUSTED".equals(errorCode)) {

            delay = Math.max(delay, 60L);
        }

        // Spread retries to reduce simultaneous requests
        long jitter = ThreadLocalRandom.current()
                .nextLong(0, 3);

        return Instant.now()
                .plusSeconds(delay + jitter);
    }
}