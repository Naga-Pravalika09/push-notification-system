package push_notification_system.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

// Enable background processing through configuration
@Configuration
@EnableScheduling
@ConditionalOnProperty(
        name = "notification.worker.enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class WorkerConfig {
}