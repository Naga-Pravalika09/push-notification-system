package push_notification_system.integration.api;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import push_notification_system.service.DeliveryProcessingService;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class NotificationApiTest extends ApiTestSupport {
    @Autowired DeliveryProcessingService processor;

    @Test
    void triggersProcessesAndReadsDeliveryHistory() throws Exception {
        send(D, user, DEVICE).andExpect(status().isCreated());
        send(T, ops, TEMPLATE).andExpect(status().isCreated());
        send(N, service, trigger(userId)).andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("QUEUED"));
        Long id = sql.queryForObject("SELECT id FROM notification WHERE user_id=?", Long.class, userId);
        // Run one job deterministically while scheduling is disabled.
        assertEquals(1, sql.update("UPDATE notification_delivery SET next_retry_at=NOW(6)-INTERVAL 1 MINUTE WHERE notification_id=?", id));
        assertTrue(processor.processNextJob());
        users.flush();
        call(get(N + "?userId=" + userId + "&status=SENT&page=0&size=5"), support)
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].renderedTitle").value("Order 42"));
        call(get(N + "/" + id), ops).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SENT"))
                .andExpect(jsonPath("$.deliveries[0].attempts").value(1))
                .andExpect(jsonPath("$.deliveries[0].fcmMessageId").isNotEmpty())
                .andExpect(jsonPath("$.deliveries[0].rawToken").doesNotHaveJsonPath());
        call(get(N + "?status=FAILED&userId=" + userId), ops)
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void recordsFailureWhenNoDeviceExists() throws Exception {
        send(T, ops, TEMPLATE).andExpect(status().isCreated());
        send(N, service, trigger(userId)).andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("FAILED"));
        users.flush();
        assertEquals("FAILED", sql.queryForObject("SELECT status FROM notification WHERE user_id=?", String.class, userId));
    }

    @Test
    void acceptsCustomTestWithoutExposingToken() throws Exception {
        send(N + "/test", ops, """
                {"token":"test-private-token","title":"Hello","body":"Welcome"}
                """).andExpect(status().isAccepted()).andExpect(jsonPath("$.status").value("QUEUED"))
                .andExpect(jsonPath("$.token").doesNotHaveJsonPath());
        assertEquals(1, sql.queryForObject("SELECT COUNT(*) FROM notification_delivery WHERE raw_token=?",
                Integer.class, "test-private-token"));
    }

    @Test
    void rejectsAmbiguousTarget() throws Exception {
        send(N + "/test", ops, """
                {"token":"browser","userId":1,"title":"Hi","body":"Test"}
                """).andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.target").exists());
    }

    @Test
    void rejectsMissingTemplate() throws Exception {
        send(N, service, trigger(userId)).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Template not found"));
    }

    @Test
    void rejectsMissingRecipient() throws Exception {
        send(N, service, trigger(999999999L)).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("User not found"));
    }

    @Test
    void rejectsMalformedJson() throws Exception {
        send(N, service, "{").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400)).andExpect(jsonPath("$.path").value(N));
    }

    @Test
    void rejectsMissingNotification() throws Exception {
        call(get(N + "/999999999"), support).andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {"size=0","page=-1","userId=0","status=INVALID","from=2026-12-31&to=2026-12-01"})
    void rejectsInvalidHistoryFilters(String query) throws Exception {
        call(get(N + "?" + query), ops).andExpect(status().isBadRequest());
    }

    @Test
    void returnsDashboardForSupport() throws Exception {
        call(get("/api/dashboard"), support).andExpect(status().isOk())
                .andExpect(jsonPath("$.sentToday").isNumber())
                .andExpect(jsonPath("$.failedToday").isNumber())
                .andExpect(jsonPath("$.sentLastSevenDays").isNumber())
                .andExpect(jsonPath("$.failedLastSevenDays").isNumber());
    }
}
