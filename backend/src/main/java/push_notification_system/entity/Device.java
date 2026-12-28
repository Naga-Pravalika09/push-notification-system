package push_notification_system.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import push_notification_system.enums.DevicePlatform;

import java.time.Instant;

@Entity
@Table(name = "device")
public class Device {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    @Column(nullable = false, unique = true, length = 2048)
    private String token;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10,
            columnDefinition = "VARCHAR(10)")
    private DevicePlatform platform;

    @CreationTimestamp
    @Column(name = "created_at",
            nullable = false,
            updatable = false)
    private Instant createdAt;

    @Column(name = "last_seen_at", nullable = false)
    private Instant lastSeenAt;

    protected Device() {
    }

    public Device(AppUser user,
                  String token,
                  DevicePlatform platform) {
        this.user = user;
        this.token = token;
        this.platform = platform;
        this.lastSeenAt = Instant.now();
    }

    public void refresh(DevicePlatform platform) {
        this.platform = platform;
        this.lastSeenAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public AppUser getUser() {
        return user;
    }

    public String getToken() {
        return token;
    }

    public DevicePlatform getPlatform() {
        return platform;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getLastSeenAt() {
        return lastSeenAt;
    }
}