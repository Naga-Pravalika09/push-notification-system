package push_notification_system.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import push_notification_system.enums.NotificationStatus;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Entity
@Table(name = "notification")
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private AppUser user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "template_id")
    private PushTemplate template;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "JSON")
    private Map<String, String> variables = new HashMap<>();

    @Column(name = "rendered_title",
            nullable = false,
            length = 65)
    private String renderedTitle;

    @Column(name = "rendered_body",
            nullable = false,
            length = 240)
    private String renderedBody;

    @Column(name = "rendered_link", length = 2048)
    private String renderedLink;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10,
            columnDefinition = "VARCHAR(10)")
    private NotificationStatus status;

    @Column(nullable = false)
    private int attempts;

    @Column(name = "last_error", columnDefinition = "TEXT")
    private String lastError;

    @CreationTimestamp
    @Column(name = "created_at",
            nullable = false,
            updatable = false)
    private Instant createdAt;

    @Column(name = "sent_at")
    private Instant sentAt;

    protected Notification() {
    }

    public Notification(
            AppUser user,
            PushTemplate template,
            Map<String, String> variables,
            String renderedTitle,
            String renderedBody,
            String renderedLink) {

        this.user = user;
        this.template = template;

        if (variables != null) {
            this.variables = new HashMap<>(variables);
        }

        this.renderedTitle = renderedTitle;
        this.renderedBody = renderedBody;
        this.renderedLink = renderedLink;
        this.status = NotificationStatus.QUEUED;
        this.attempts = 0;
    }

    public void markSent(int attempts) {
        this.status = NotificationStatus.SENT;
        this.attempts = attempts;
        this.sentAt = Instant.now();
        this.lastError = null;
    }

    public void markFailed(String reason, int attempts) {
        this.status = NotificationStatus.FAILED;
        this.lastError = reason;
        this.attempts = attempts;
        this.sentAt = null;
    }

    public void markQueued(int attempts, String lastError) {
        this.status = NotificationStatus.QUEUED;
        this.attempts = attempts;
        this.lastError = lastError;
        this.sentAt = null;
    }

    public Long getId() {
        return id;
    }

    public AppUser getUser() {
        return user;
    }

    public PushTemplate getTemplate() {
        return template;
    }

    public Map<String, String> getVariables() {
        return Map.copyOf(variables);
    }

    public String getRenderedTitle() {
        return renderedTitle;
    }

    public String getRenderedBody() {
        return renderedBody;
    }

    public String getRenderedLink() {
        return renderedLink;
    }

    public NotificationStatus getStatus() {
        return status;
    }

    public int getAttempts() {
        return attempts;
    }

    public String getLastError() {
        return lastError;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getSentAt() {
        return sentAt;
    }
}