package push_notification_system.integration.api;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpMethod;

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class SecurityApiTest extends ApiTestSupport {
    @ParameterizedTest
    @CsvSource({
            "GET,/api/me,SERVICE", "GET,/api/dashboard,USER",
            "POST,/api/devices,SERVICE", "DELETE,/api/devices/1,SERVICE",
            "GET,/api/push-templates,SUPPORT", "POST,/api/push-templates,SUPPORT",
            "GET,/api/push-templates/1,USER", "PUT,/api/push-templates/1,SUPPORT",
            "DELETE,/api/push-templates/1,SUPPORT", "POST,/api/notifications,OPS",
            "POST,/api/notifications/test,SERVICE", "GET,/api/notifications,USER",
            "GET,/api/notifications/1,USER"
    })
    void enforcesAuthenticationAndRole(String method, String path, String role) throws Exception {
        var verb = HttpMethod.valueOf(method);
        mvc.perform(request(verb, path)).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401)).andExpect(jsonPath("$.path").value(path));
        String jwt = switch (role) {
            case "OPS" -> ops;
            case "SUPPORT" -> support;
            case "SERVICE" -> service;
            default -> user;
        };
        call(request(verb, path), jwt).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403)).andExpect(jsonPath("$.path").value(path));
    }

    @Test
    void rejectsInvalidJwtClaimsAndMalformedTokens() throws Exception {
        for (String jwt : List.of("bad-token",
                sign(userId, List.of("USER"), issuer, audience, -600),
                sign(userId, List.of("USER"), "wrong-issuer", audience, 300),
                sign(userId, List.of("USER"), issuer, "wrong-audience", 300))) {
            call(get("/api/me"), jwt).andExpect(status().isUnauthorized());
        }
    }

    @Test
    void ignoresUnknownAndMalformedRoles() throws Exception {
        call(get("/api/dashboard"), token(userId, "ADMIN")).andExpect(status().isForbidden());
        call(get("/api/dashboard"), sign(userId, "OPS", issuer, audience, 300))
                .andExpect(status().isForbidden());
    }
}
