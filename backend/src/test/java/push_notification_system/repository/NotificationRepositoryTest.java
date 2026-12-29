package push_notification_system.repository;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import push_notification_system.specification.NotificationSpecification;

import java.time.Instant;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static push_notification_system.enums.NotificationStatus.*;

class NotificationRepositoryTest extends RepositoryTestSupport {
    @Test
    void reloadsJsonAndFindsParentForUpdate() {
        var n = message(user("alice"));
        reload();
        var loaded = notifications.findByIdForUpdate(n.getId()).orElseThrow();
        assertEquals(Map.of("order", "42"), loaded.getVariables());
        assertEquals(QUEUED, loaded.getStatus());
    }

    @Test
    void filtersByRecipientStatusAndHalfOpenDateRange() {
        var a = user("alice");
        var first = message(a);
        var end = message(a);
        var before = message(a);
        var otherId = message(user("bob")).getId();
        var failed = message(a);
        var failedId = failed.getId();
        failed.markFailed("UNAVAILABLE", 3);
        reload();

        // Use the same timestamp precision as MySQL.
        var start = Instant.parse("2026-01-10T00:00:00Z");
        var stop = start.plusSeconds(86400);
        sql.update("UPDATE notification SET created_at=FROM_UNIXTIME(?) WHERE id IN (?,?,?,?,?)",
                start.getEpochSecond(), first.getId(), end.getId(), before.getId(), otherId, failedId);
        sql.update("UPDATE notification SET created_at=FROM_UNIXTIME(?) WHERE id=?",
                stop.getEpochSecond(), end.getId());
        sql.update("UPDATE notification SET created_at=FROM_UNIXTIME(?) WHERE id=?",
                start.getEpochSecond() - 1, before.getId());
        var filter = NotificationSpecification.filter(a.getId(), QUEUED, start, stop);
        var page = notifications.findAll(filter, PageRequest.of(0, 10));
        assertEquals(1, page.getTotalElements());
        assertEquals(first.getId(), page.getContent().getFirst().getId());
        assertEquals(2, notifications.countByStatusAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                QUEUED, start, stop));
    }

    @Test
    void pagesHistoryNewestIdFirst() {
        var a = user("alice");
        var first = message(a);
        message(a);
        reload();
        var page = notifications.findAll(NotificationSpecification.filter(a.getId(), null, null, null),
                PageRequest.of(1, 1, Sort.by("id").descending()));
        assertEquals(2, page.getTotalPages());
        assertEquals(first.getId(), page.getContent().getFirst().getId());
    }
}
