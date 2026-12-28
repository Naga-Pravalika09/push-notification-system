package push_notification_system.service;

import org.springframework.stereotype.Service;
import push_notification_system.dto.response.RenderedNotification;
import push_notification_system.exception.BadRequestException;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class TemplateRenderer {

    private static final int MAX_TITLE_LENGTH = 65;
    private static final int MAX_BODY_LENGTH = 240;
    private static final int MAX_LINK_LENGTH = 2048;

    // Match placeholders such as {{orderId}}
    private static final Pattern PLACEHOLDER =
            Pattern.compile("\\{\\{([a-zA-Z0-9_]+)\\}\\}");

    // Validate template syntax before saving
    public void validateTemplate(
            String title,
            String body,
            String linkUrl) {

        validateSyntax(title, "title");
        validateSyntax(body, "body");

        if (linkUrl != null) {
            validateSyntax(linkUrl, "linkUrl");

            String sampleUrl = PLACEHOLDER
                    .matcher(linkUrl)
                    .replaceAll("sample");

            validateLink(sampleUrl);
        }

        // Reject oversized static content immediately
        if (!PLACEHOLDER.matcher(title).find()) {
            validateLength(title, MAX_TITLE_LENGTH, "title");
        }

        if (!PLACEHOLDER.matcher(body).find()) {
            validateLength(body, MAX_BODY_LENGTH, "body");
        }
    }

    // Render all fields and collect missing variables
    public RenderedNotification render(
            String title,
            String body,
            String linkUrl,
            Map<String, String> variables) {

        validateSyntax(title, "title");
        validateSyntax(body, "body");

        if (linkUrl != null) {
            validateSyntax(linkUrl, "linkUrl");
        }

        Map<String, String> values =
                variables == null ? Map.of() : variables;

        Map<String, String> missingVariables =
                new LinkedHashMap<>();

        String renderedTitle =
                replaceVariables(title, values, missingVariables);

        String renderedBody =
                replaceVariables(body, values, missingVariables);

        String renderedLink = linkUrl == null
                ? null
                : replaceVariables(linkUrl, values, missingVariables);

        if (!missingVariables.isEmpty()) {
            throw new BadRequestException(
                    "Missing required template variables",
                    missingVariables
            );
        }

        validateLength(renderedTitle, MAX_TITLE_LENGTH, "title");
        validateLength(renderedBody, MAX_BODY_LENGTH, "body");

        if (renderedLink != null) {
            validateLink(renderedLink);
        }

        return new RenderedNotification(
                renderedTitle,
                renderedBody,
                renderedLink
        );
    }

    // Substitute variables without interpreting replacement characters
    private String replaceVariables(
            String input,
            Map<String, String> variables,
            Map<String, String> missingVariables) {

        Matcher matcher = PLACEHOLDER.matcher(input);

        StringBuilder result = new StringBuilder();

        while (matcher.find()) {

            String key = matcher.group(1);
            String value = variables.get(key);

            if (value == null) {
                missingVariables.put(
                        "variables." + key,
                        "Required"
                );

                value = "";
            }

            matcher.appendReplacement(
                    result,
                    Matcher.quoteReplacement(value)
            );
        }

        matcher.appendTail(result);

        return result.toString();
    }

    // Reject incomplete or malformed placeholders
    private void validateSyntax(String text, String field) {

        if (text == null || text.isBlank()) {
            throw new BadRequestException(
                    "Invalid notification content",
                    Map.of(field, "Field is required")
            );
        }

        String remaining = PLACEHOLDER
                .matcher(text)
                .replaceAll("");

        if (remaining.contains("{") || remaining.contains("}")) {
            throw new BadRequestException(
                    "Invalid placeholder syntax",
                    Map.of(field, "Use {{variableName}} format")
            );
        }
    }

    // Count Unicode code points for rendered message limits
    private void validateLength(
            String value,
            int maximum,
            String field) {

        if (value == null || value.isBlank()) {
            throw new BadRequestException(
                    "Invalid notification content",
                    Map.of(field, "Field cannot be blank")
            );
        }

        int length = value.codePointCount(0, value.length());

        if (length > maximum) {
            throw new BadRequestException(
                    "Rendered message exceeds allowed length",
                    Map.of(
                            field,
                            "Maximum " + maximum + " characters allowed"
                    )
            );
        }
    }

    // Allow only absolute HTTPS notification links
    private void validateLink(String linkUrl) {

        validateLength(linkUrl, MAX_LINK_LENGTH, "linkUrl");

        try {
            URI uri = URI.create(linkUrl);

            if (!"https".equalsIgnoreCase(uri.getScheme())
                    || uri.getHost() == null
                    || uri.getUserInfo() != null) {

                throw new IllegalArgumentException();
            }

        } catch (IllegalArgumentException ex) {
            throw new BadRequestException(
                    "Invalid notification link",
                    Map.of(
                            "linkUrl",
                            "Provide a valid HTTPS URL"
                    )
            );
        }
    }
}