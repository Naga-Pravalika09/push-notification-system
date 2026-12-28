package push_notification_system.mapper;

import push_notification_system.dto.response.PushTemplateResponse;
import push_notification_system.entity.PushTemplate;

// Map template entities to API responses
public final class PushTemplateMapper {

    private PushTemplateMapper() {
    }

    public static PushTemplateResponse toResponse(
            PushTemplate template) {

        return new PushTemplateResponse(
                template.getId(),
                template.getName(),
                template.getTitle(),
                template.getBody(),
                template.getLinkUrl(),
                template.getCreatedAt(),
                template.getUpdatedAt()
        );
    }
}