package push_notification_system.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import push_notification_system.entity.Device;

import java.util.List;
import java.util.Optional;

public interface DeviceRepository
        extends JpaRepository<Device, Long> {

    Optional<Device> findByToken(String token);

    List<Device> findAllByUser_Id(Long userId);

    Optional<Device> findByIdAndUser_Id(
            Long id,
            Long userId
    );

    boolean existsByToken(String token);
}