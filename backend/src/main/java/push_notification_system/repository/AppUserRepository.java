package push_notification_system.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import push_notification_system.entity.AppUser;

import java.util.Optional;

public interface AppUserRepository
        extends JpaRepository<AppUser, Long> {

    Optional<AppUser> findByEmail(String email);

    boolean existsByEmail(String email);

    // Resolve a verified Firebase identity to a local user.
    Optional<AppUser> findByFirebaseUid(String firebaseUid);
}