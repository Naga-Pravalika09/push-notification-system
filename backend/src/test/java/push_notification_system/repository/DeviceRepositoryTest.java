package push_notification_system.repository;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import push_notification_system.entity.Device;

import static org.junit.jupiter.api.Assertions.*;
import static push_notification_system.enums.DevicePlatform.WEB;

class DeviceRepositoryTest extends RepositoryTestSupport {
    @Test
    void scopesDevicesToTheirOwner() {
        var a = user("alice");
        var b = user("bob");
        var d = devices.saveAndFlush(new Device(a, "token-a", WEB));
        devices.saveAndFlush(new Device(b, "token-b", WEB));
        reload();
        assertTrue(devices.existsByToken("token-a"));
        assertEquals(d.getId(), devices.findByToken("token-a").orElseThrow().getId());
        assertTrue(devices.findByIdAndUser_Id(d.getId(), a.getId()).isPresent());
        assertTrue(devices.findByIdAndUser_Id(d.getId(), b.getId()).isEmpty());
        var owned = devices.findAllByUser_Id(a.getId());
        assertEquals(1, owned.size());
        assertEquals(d.getId(), owned.getFirst().getId());
    }

    @Test
    void rejectsTokenReuseAcrossUsers() {
        var a = user("alice");
        var b = user("bob");
        devices.saveAndFlush(new Device(a, "shared", WEB));
        assertThrows(DataIntegrityViolationException.class,
                () -> devices.saveAndFlush(new Device(b, "shared", WEB)));
    }
}
