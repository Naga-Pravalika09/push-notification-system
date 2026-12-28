package push_notification_system.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.messaging.FirebaseMessaging;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;

// Initialize Firebase only when real delivery is enabled
@Configuration
@ConditionalOnProperty(
        name = "notification.fcm.mode",
        havingValue = "real"
)
public class FirebaseConfig {

    @Bean(destroyMethod = "delete")
    public FirebaseApp firebaseApp(

            @Value("${notification.fcm.connect-timeout-ms:3000}")
            int connectTimeout,

            @Value("${notification.fcm.read-timeout-ms:5000}")
            int readTimeout

    ) throws IOException {

        // Load credentials from the configured environment
        GoogleCredentials credentials =
                GoogleCredentials.getApplicationDefault();

        FirebaseOptions options = FirebaseOptions.builder()
                .setCredentials(credentials)
                .setConnectTimeout(connectTimeout)
                .setReadTimeout(readTimeout)
                .build();

        return FirebaseApp.initializeApp(options);
    }

    @Bean
    public FirebaseMessaging firebaseMessaging(
            FirebaseApp firebaseApp) {

        return FirebaseMessaging.getInstance(firebaseApp);
    }
}