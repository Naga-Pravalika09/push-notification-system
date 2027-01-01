package push_notification_system.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import push_notification_system.entity.PushTemplate;

import java.util.Optional;

public interface PushTemplateRepository
        extends JpaRepository<PushTemplate, Long> {

    Optional<PushTemplate> findByNameAndDeletedFalse(
            String name
    );

    Optional<PushTemplate> findByIdAndDeletedFalse(
            Long id
    );

    Page<PushTemplate> findAllByDeletedFalse(
            Pageable pageable
    );

    boolean existsByNameAndDeletedFalse(String name);

    boolean existsByNameAndDeletedFalseAndIdNot(
            String name,
            Long id
    );
}