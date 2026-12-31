
package push_notification_system.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.api.client.http.javanet.NetHttpTransport;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;

@Configuration
@ConditionalOnProperty(
        name = "firebase.admin.enabled",
        havingValue = "true"
)
public class FirebaseConfig {

    // Firebase Admin is initialized for authentication,
    // independently of the push delivery mode.
    @Bean(destroyMethod = "delete")
    public FirebaseApp firebaseApp(
            @Value("${firebase.project-id}") String projectId,

            @Value("${notification.fcm.connect-timeout-ms:3000}")
            int connectTimeout,

            @Value("${notification.fcm.read-timeout-ms:5000}")
            int readTimeout
    ) throws IOException {

        GoogleCredentials credentials =
                GoogleCredentials.getApplicationDefault();

        FirebaseOptions options = FirebaseOptions.builder()
                .setCredentials(credentials)
                .setProjectId(projectId)
                .setHttpTransport(new NetHttpTransport())
                .setConnectTimeout(connectTimeout)
                .setReadTimeout(readTimeout)
                .build();

        return FirebaseApp.initializeApp(options);
    }

    // Real push delivery is enabled only when explicitly configured.
    @Bean
    @ConditionalOnProperty(
            name = "notification.fcm.mode",
            havingValue = "real"
    )
    public FirebaseMessaging firebaseMessaging(
            FirebaseApp firebaseApp
    ) {
        return FirebaseMessaging.getInstance(firebaseApp);
    }
}
