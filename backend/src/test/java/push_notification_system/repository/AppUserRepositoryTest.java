package push_notification_system.repository;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import static org.junit.jupiter.api.Assertions.*;

class AppUserRepositoryTest extends RepositoryTestSupport {
    @Test
    void resolvesEmailAndFirebaseIdentity() {
        var u = user("alice");
        sql.update("UPDATE app_user SET firebase_uid=? WHERE id=?", "uid-a", u.getId());
        reload();
        assertTrue(users.existsByEmail(u.getEmail()));
        assertEquals(u.getId(), users.findByEmail(u.getEmail()).orElseThrow().getId());
        assertEquals(u.getId(), users.findByFirebaseUid("uid-a").orElseThrow().getId());
        assertTrue(users.findByFirebaseUid("unknown").isEmpty());
    }

    @Test
    void rejectsDuplicateEmail() {
        user("alice");
        assertThrows(DataIntegrityViolationException.class, () -> user("alice"));
    }

    @Test
    void rejectsDuplicateFirebaseUid() {
        var a = user("alice");
        var b = user("bob");
        String update = "UPDATE app_user SET firebase_uid='shared' WHERE id=?";
        sql.update(update, a.getId());
        assertThrows(DataIntegrityViolationException.class, () -> sql.update(update, b.getId()));
    }
}
