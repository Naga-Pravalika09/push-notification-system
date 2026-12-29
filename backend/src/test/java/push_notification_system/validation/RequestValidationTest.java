package push_notification_system.validation;

import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import push_notification_system.dto.request.*;

import java.util.*;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static push_notification_system.enums.DevicePlatform.WEB;

class RequestValidationTest {
    private static final ValidatorFactory factory = Validation.buildDefaultValidatorFactory();

    @AfterAll
    static void closeFactory() {
        factory.close();
    }

    private static void valid(Object input) {
        var errors = factory.getValidator().validate(input);
        assertTrue(errors.isEmpty(), errors::toString);
    }

    private static void invalid(Object input, String field) {
        var errors = factory.getValidator().validate(input);
        assertTrue(errors.stream().anyMatch(error ->
                        error.getPropertyPath().iterator().next().getName().equals(field)),
                () -> "Expected violation on " + field + ", got " + errors);
    }

    @Test
    void acceptsExactLengthLimits() {
        valid(new DeviceRegistrationRequest("a".repeat(2048), WEB));
        valid(new PushTemplateRequest("a".repeat(100), "t".repeat(500),
                "b".repeat(10000), "x".repeat(2048)));
        valid(new NotificationRequest(1L, "a".repeat(100), variables(50)));
        valid(new TestNotificationRequest(null, "a".repeat(2048), null, variables(50),
                "t".repeat(500), "b".repeat(10000), "x".repeat(2048)));
        valid(new TestNotificationRequest(1L, null, "a".repeat(100), null, null, null, null));
    }

    @Test
    void validatesDeviceRegistration() {
        invalid(new DeviceRegistrationRequest(null, WEB), "token");
        invalid(new DeviceRegistrationRequest("token", null), "platform");
        valid(new DeviceRegistrationRequest("abc:123_-", WEB));
    }

    static Stream<String> invalidTokens() {
        return Stream.of("", " ", "has space", "tab\there", "é", "x".repeat(2049));
    }

    @ParameterizedTest
    @MethodSource("invalidTokens")
    void rejectsInvalidTokensOnBothRequests(String token) {
        invalid(new DeviceRegistrationRequest(token, WEB), "token");
        invalid(new TestNotificationRequest(null, token, null, null, "T", "B", null), "token");
    }

    @Test
    void validatesTemplateFields() {
        valid(new PushTemplateRequest("order_1-shipped", "Hello {{name}}", "Body", null));
        for (String name : Arrays.asList(null, "", " ", "a b", "a/b", "x".repeat(101))) {
            invalid(new PushTemplateRequest(name, "T", "B", null), "name");
        }
        for (String blank : Arrays.asList(null, "", " ")) {
            invalid(new PushTemplateRequest("a", blank, "B", null), "title");
            invalid(new PushTemplateRequest("a", "T", blank, null), "body");
        }
        invalid(new PushTemplateRequest("a", "x".repeat(501), "B", null), "title");
        invalid(new PushTemplateRequest("a", "T", "x".repeat(10001), null), "body");
        invalid(new PushTemplateRequest("a", "T", "B", "x".repeat(2049)), "linkUrl");
    }

    @Test
    void validatesRecipientAndTemplate() {
        valid(new NotificationRequest(1L, "order", null));
        invalid(new NotificationRequest(null, "order", null), "userId");
        for (long id : new long[]{0, -1}) {
            invalid(new NotificationRequest(id, "order", null), "userId");
            invalid(new TestNotificationRequest(id, null, "order", null, null, null, null), "userId");
        }
        for (String name : Arrays.asList(null, "", " ", "x".repeat(101))) {
            invalid(new NotificationRequest(1L, name, null), "template");
        }
    }

    @Test
    void rejectsOversizedTestContent() {
        invalid(new TestNotificationRequest(1L, null, "a".repeat(101), null, null, null, null), "template");
        invalid(new TestNotificationRequest(1L, null, null, null, "t".repeat(501), "B", null), "title");
        invalid(new TestNotificationRequest(1L, null, null, null, "T", "b".repeat(10001), null), "body");
        invalid(new TestNotificationRequest(1L, null, null, null, "T", "B", "x".repeat(2049)), "linkUrl");
    }

    // Exercise the map size and entry limits independently.
    static Map<String, String> variables(int count) {
        Map<String, String> values = new HashMap<>();
        values.put("x".repeat(100), "v".repeat(2048));
        for (int i = 1; i < count; i++) {
            values.put("key" + i, "value");
        }
        return values;
    }

    static Stream<Map<String, String>> invalidVariables() {
        return Stream.of(variables(51), Map.of(" ", "v"), Map.of("k".repeat(101), "v"),
                Map.of("key", "v".repeat(2049)), Collections.singletonMap("key", null),
                Collections.singletonMap(null, "value"));
    }

    @ParameterizedTest(name = "Invalid variable map {index}")
    @MethodSource("invalidVariables")
    void checksVariablesOnBothRequests(Map<String, String> values) {
        invalid(new NotificationRequest(1L, "order", values), "variables");
        invalid(new TestNotificationRequest(1L, null, "order", values, null, null, null), "variables");
    }
}
