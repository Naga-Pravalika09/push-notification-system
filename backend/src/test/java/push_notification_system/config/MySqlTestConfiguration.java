package push_notification_system.config;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.mysql.MySQLContainer;

@TestConfiguration(proxyBeanMethods = false)
public class MySqlTestConfiguration {

    // Start an isolated MySQL database for integration tests.
    @Bean
    @ServiceConnection
    public MySQLContainer mysqlContainer() {

        return new MySQLContainer("mysql:8.0.46")
                .withDatabaseName("push_notification_test")
                .withUsername("test_user")
                .withPassword("test_password");
    }
}