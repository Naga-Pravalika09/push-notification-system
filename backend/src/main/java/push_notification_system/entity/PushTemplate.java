package push_notification_system.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(name = "push_template")
public class PushTemplate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(nullable = false, length = 500)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String body;

    @Column(name = "link_url", length = 2048)
    private String linkUrl;

    @Column(name = "is_deleted", nullable = false,
            columnDefinition = "BOOLEAN")
    private boolean deleted;

    @CreationTimestamp
    @Column(name = "created_at",
            nullable = false,
            updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected PushTemplate() {
    }

    public PushTemplate(String name,
                        String title,
                        String body,
                        String linkUrl) {
        this.name = name;
        this.title = title;
        this.body = body;
        this.linkUrl = linkUrl;
        this.deleted = false;
    }

    public void update(String name,
                       String title,
                       String body,
                       String linkUrl) {
        this.name = name;
        this.title = title;
        this.body = body;
        this.linkUrl = linkUrl;
    }

    public void softDelete() {
        this.deleted = true;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getTitle() {
        return title;
    }

    public String getBody() {
        return body;
    }

    public String getLinkUrl() {
        return linkUrl;
    }

    public boolean isDeleted() {
        return deleted;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}