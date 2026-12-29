package push_notification_system;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import push_notification_system.config.MySqlTestConfiguration;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Import(MySqlTestConfiguration.class)
class BackendApplicationTests {

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void contextLoads() {

		// Verify that the application uses the isolated database.
		String database = jdbcTemplate.queryForObject(
				"SELECT DATABASE()",
				String.class
		);

		assertEquals("push_notification_test", database);
	}

	@Test
	void shouldApplyFlywayMigrations() {

		// Verify that database migrations completed successfully.
		Integer migrations = jdbcTemplate.queryForObject(
				"""
                SELECT COUNT(*)
                FROM flyway_schema_history
                WHERE success = 1
                AND version IS NOT NULL
                """,
				Integer.class
		);

		assertNotNull(migrations);
		assertTrue(migrations >= 6);
	}

	@Test
	void shouldCreateNotificationTables() {

		// Verify the core notification tables.
		Integer tableCount = jdbcTemplate.queryForObject(
				"""
                SELECT COUNT(*)
                FROM information_schema.tables
                WHERE table_schema = DATABASE()
                AND table_name IN (
                    'app_user',
                    'device',
                    'notification',
                    'notification_delivery'
                )
                """,
				Integer.class
		);

		assertEquals(4, tableCount);
	}
}