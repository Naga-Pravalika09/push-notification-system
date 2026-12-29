package push_notification_system.repository;

import jakarta.persistence.EntityManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import push_notification_system.config.MySqlTestConfiguration;
import push_notification_system.entity.*;
import push_notification_system.enums.UserRole;

import java.util.Map;

@SpringBootTest
@ActiveProfiles("test")
@Import(MySqlTestConfiguration.class)
@Transactional
abstract class RepositoryTestSupport {
    @Autowired EntityManager em;
    @Autowired JdbcTemplate sql;
    @Autowired AppUserRepository users;
    @Autowired DeviceRepository devices;
    @Autowired PushTemplateRepository templates;
    @Autowired NotificationRepository notifications;
    @Autowired NotificationDeliveryRepository jobs;

    AppUser user(String name) {
        return users.saveAndFlush(new AppUser(name, name + "@example.test", UserRole.USER));
    }

    Notification message(AppUser recipient) {
        return notifications.saveAndFlush(new Notification(recipient, null,
                Map.of("order", "42"), "Order 42", "Shipped", null));
    }

    // Force the next lookup to read MySQL.
    void reload() {
        em.flush();
        em.clear();
    }
}
