package push_notification_system.mapper;

import push_notification_system.dto.response.DeviceResponse;
import push_notification_system.entity.Device;

// Convert device entities into safe API responses
public final class DeviceMapper {

    private DeviceMapper() {
    }

    public static DeviceResponse toResponse(Device device) {

        return new DeviceResponse(
                device.getId(),
                device.getUser().getId(),
                device.getPlatform(),
                device.getCreatedAt(),
                device.getLastSeenAt()
        );
    }
}