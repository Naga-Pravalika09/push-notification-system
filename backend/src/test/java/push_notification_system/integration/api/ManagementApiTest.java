package push_notification_system.integration.api;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import push_notification_system.enums.UserRole;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ManagementApiTest extends ApiTestSupport {
    @Test
    void readsProfileAndChecksStoredRole() throws Exception {
        call(get("/api/me"), user).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(userId))
                .andExpect(jsonPath("$.role").value("USER"));
        call(get("/api/me"), token(userId, "OPS")).andExpect(status().isForbidden());
    }

    @Test
    void registersRefreshesAndRemovesOwnedDevice() throws Exception {
        send(D, user, DEVICE).andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value(userId))
                .andExpect(jsonPath("$.token").doesNotHaveJsonPath());
        Long id = sql.queryForObject("SELECT id FROM device WHERE user_id=?", Long.class, userId);
        send(D, user, DEVICE).andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(id));
        call(delete(D + "/" + id), user).andExpect(status().isNoContent());
        users.flush();
        assertEquals(0, sql.queryForObject("SELECT COUNT(*) FROM device WHERE id=?", Integer.class, id));
    }

    @Test
    void removesOnlyOwnTokenAndAllowsRepeatedRemoval() throws Exception {
        send(D, user, DEVICE).andExpect(status().isCreated());
        String other = token(account(UserRole.USER), "USER");
        call(delete(D + "/by-token").contentType("application/json").content(DEVICE), other)
                .andExpect(status().isNoContent());
        users.flush();
        assertEquals(1, sql.queryForObject("SELECT COUNT(*) FROM device WHERE user_id=?", Integer.class, userId));
        call(delete(D + "/by-token").contentType("application/json").content(DEVICE), user)
                .andExpect(status().isNoContent());
        call(delete(D + "/by-token").contentType("application/json").content(DEVICE), user)
                .andExpect(status().isNoContent());
        users.flush();
        assertEquals(0, sql.queryForObject("SELECT COUNT(*) FROM device WHERE user_id=?", Integer.class, userId));
    }

    @Test
    void rejectsTakingOverAnotherDevice() throws Exception {
        send(D, user, DEVICE).andExpect(status().isCreated());
        send(D, token(account(UserRole.USER), "USER"), DEVICE).andExpect(status().isConflict());
    }

    @Test
    void hidesOtherOwnersDevice() throws Exception {
        send(D, user, DEVICE).andExpect(status().isCreated());
        Long id = sql.queryForObject("SELECT id FROM device WHERE user_id=?", Long.class, userId);
        call(delete(D + "/" + id), support).andExpect(status().isNotFound());
        assertEquals(userId, sql.queryForObject("SELECT user_id FROM device WHERE id=?", Long.class, id));
    }

    @Test
    void validatesDeviceBeforeSaving() throws Exception {
        send(D, user, "{}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.token").exists())
                .andExpect(jsonPath("$.fieldErrors.platform").exists());
    }

    @Test
    void managesTemplateAndPreservesDeletedRow() throws Exception {
        send(T, ops, TEMPLATE).andExpect(status().isCreated());
        Long id = sql.queryForObject("SELECT id FROM push_template WHERE name='shipping'", Long.class);
        String path = T + "/" + id;
        call(get(path), ops).andExpect(status().isOk()).andExpect(jsonPath("$.name").value("shipping"));
        call(get(T + "?page=0&size=1"), ops).andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(id));
        call(put(path).contentType("application/json").content(TEMPLATE.replace("Shipped", "Delivered")), ops)
                .andExpect(status().isOk()).andExpect(jsonPath("$.body").value("Delivered"));
        call(delete(path), ops).andExpect(status().isNoContent());
        users.flush();
        assertTrue(sql.queryForObject("SELECT is_deleted FROM push_template WHERE id=?", Boolean.class, id));
        call(get(path), ops).andExpect(status().isNotFound());
    }

    @Test
    void rejectsDuplicateTemplate() throws Exception {
        send(T, ops, TEMPLATE).andExpect(status().isCreated());
        send(T, ops, TEMPLATE).andExpect(status().isConflict());
    }

    @Test
    void rejectsInvalidTemplate() throws Exception {
        send(T, ops, "{}").andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.name").exists());
    }

    @Test
    void rejectsInvalidPage() throws Exception {
        call(get(T + "?size=101"), ops).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {"PUT", "DELETE"})
    void rejectsMissingTemplate(String method) throws Exception {
        String path = T + "/999999999";
        call(method.equals("PUT") ? put(path).contentType("application/json").content(TEMPLATE)
                : delete(path), ops).andExpect(status().isNotFound());
    }
}
