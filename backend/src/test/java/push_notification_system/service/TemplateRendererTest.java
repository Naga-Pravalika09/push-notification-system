package push_notification_system.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import push_notification_system.dto.response.RenderedNotification;
import push_notification_system.exception.BadRequestException;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class TemplateRendererTest {

    private TemplateRenderer templateRenderer;

    @BeforeEach
    void setUp() {
        templateRenderer = new TemplateRenderer();
    }

    @Test
    @DisplayName("Replace variables in notification content")
    void shouldRenderTemplateSuccessfully() {

        Map<String, String> variables = Map.of(
                "name", "Pravalika",
                "amount", "2500",
                "paymentId", "PAY-101"
        );

        RenderedNotification result = templateRenderer.render(
                "Payment successful",
                "Hi {{name}}, payment of ₹{{amount}} received.",
                "https://example.com/payments/{{paymentId}}",
                variables
        );

        assertAll(
                () -> assertEquals(
                        "Payment successful",
                        result.title()
                ),
                () -> assertEquals(
                        "Hi Pravalika, payment of ₹2500 received.",
                        result.body()
                ),
                () -> assertEquals(
                        "https://example.com/payments/PAY-101",
                        result.linkUrl()
                )
        );
    }

    @Test
    @DisplayName("Replace repeated variables")
    void shouldReplaceRepeatedVariables() {

        RenderedNotification result = templateRenderer.render(
                "Hello {{name}}",
                "Welcome {{name}}, thank you {{name}}",
                null,
                Map.of("name", "Pravalika")
        );

        assertEquals("Hello Pravalika", result.title());

        assertEquals(
                "Welcome Pravalika, thank you Pravalika",
                result.body()
        );
    }

    @Test
    @DisplayName("Render messages without placeholders")
    void shouldRenderPlainNotification() {

        RenderedNotification result = templateRenderer.render(
                "Welcome",
                "Your account was created successfully.",
                null,
                null
        );

        assertEquals("Welcome", result.title());

        assertEquals(
                "Your account was created successfully.",
                result.body()
        );

        assertNull(result.linkUrl());
    }

    @Test
    @DisplayName("Reject missing template variables")
    void shouldRejectMissingVariables() {

        BadRequestException exception = assertThrows(
                BadRequestException.class,
                () -> templateRenderer.render(
                        "Order {{orderId}}",
                        "Arrives on {{eta}}",
                        null,
                        Map.of("orderId", "ORD-101")
                )
        );

        assertEquals(
                "Missing required template variables",
                exception.getMessage()
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{{name}",
            "{name}",
            "{{}}",
            "{{first-name}}",
            "{{ name }}"
    })
    @DisplayName("Reject malformed placeholders")
    void shouldRejectInvalidPlaceholders(String placeholder) {

        assertThrows(
                BadRequestException.class,
                () -> templateRenderer.validateTemplate(
                        "Welcome",
                        placeholder,
                        null
                )
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "http://example.com",
            "ftp://example.com",
            "javascript:alert(1)",
            "invalid-url",
            "https://user:password@example.com"
    })
    @DisplayName("Reject invalid notification links")
    void shouldRejectInvalidLinks(String link) {

        assertThrows(
                BadRequestException.class,
                () -> templateRenderer.render(
                        "Welcome",
                        "Test message",
                        link,
                        Map.of()
                )
        );
    }

    @Test
    @DisplayName("Accept a title containing exactly 65 characters")
    void shouldAcceptMaximumTitleLength() {

        String title = "A".repeat(65);

        RenderedNotification result = templateRenderer.render(
                title,
                "Valid message",
                null,
                Map.of()
        );

        assertEquals(title, result.title());
    }

    @Test
    @DisplayName("Reject a title exceeding 65 characters")
    void shouldRejectLongTitle() {

        assertThrows(
                BadRequestException.class,
                () -> templateRenderer.render(
                        "A".repeat(66),
                        "Valid message",
                        null,
                        Map.of()
                )
        );
    }

    @Test
    @DisplayName("Accept a body containing exactly 240 characters")
    void shouldAcceptMaximumBodyLength() {

        String body = "B".repeat(240);

        RenderedNotification result = templateRenderer.render(
                "Valid title",
                body,
                null,
                Map.of()
        );

        assertEquals(body, result.body());
    }

    @Test
    @DisplayName("Reject a body exceeding 240 characters")
    void shouldRejectLongBody() {

        assertThrows(
                BadRequestException.class,
                () -> templateRenderer.render(
                        "Valid title",
                        "B".repeat(241),
                        null,
                        Map.of()
                )
        );
    }

    @Test
    @DisplayName("Validate length after variable substitution")
    void shouldRejectOversizedRenderedContent() {

        assertThrows(
                BadRequestException.class,
                () -> templateRenderer.render(
                        "Hello {{name}}",
                        "Welcome",
                        null,
                        Map.of("name", "A".repeat(70))
                )
        );
    }

    @Test
    @DisplayName("Preserve special characters in replacement values")
    void shouldPreserveSpecialCharacters() {

        RenderedNotification result = templateRenderer.render(
                "Payment",
                "Amount: {{amount}}",
                null,
                Map.of("amount", "$100")
        );

        assertEquals("Amount: $100", result.body());
    }

    @Test
    @DisplayName("Count Unicode characters correctly")
    void shouldSupportUnicodeCharacters() {

        String title = "😊".repeat(65);

        RenderedNotification result = templateRenderer.render(
                title,
                "Payment received",
                null,
                Map.of()
        );

        assertEquals(title, result.title());
    }

    @Test
    @DisplayName("Reject blank notification titles")
    void shouldRejectBlankTitle() {

        assertThrows(
                BadRequestException.class,
                () -> templateRenderer.render(
                        "   ",
                        "Valid body",
                        null,
                        Map.of()
                )
        );
    }

    @Test
    @DisplayName("Reject blank notification bodies")
    void shouldRejectBlankBody() {

        assertThrows(
                BadRequestException.class,
                () -> templateRenderer.render(
                        "Valid title",
                        "   ",
                        null,
                        Map.of()
                )
        );
    }

    @Test
    @DisplayName("Accept valid templates with optional links")
    void shouldValidateCorrectTemplate() {

        assertDoesNotThrow(
                () -> templateRenderer.validateTemplate(
                        "Order {{orderId}}",
                        "Your order arrives on {{eta}}",
                        "https://example.com/orders/{{orderId}}"
                )
        );
    }
}