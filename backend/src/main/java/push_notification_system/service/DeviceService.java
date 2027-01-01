package push_notification_system.service;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import push_notification_system.dto.request.DeviceRegistrationRequest;
import push_notification_system.dto.response.DeviceResponse;
import push_notification_system.entity.AppUser;
import push_notification_system.entity.Device;
import push_notification_system.exception.DuplicateResourceException;
import push_notification_system.exception.ResourceNotFoundException;
import push_notification_system.mapper.DeviceMapper;
import push_notification_system.repository.AppUserRepository;
import push_notification_system.repository.DeviceRepository;
import push_notification_system.security.CurrentUser;

@Service
public class DeviceService {

    private final DeviceRepository deviceRepository;
    private final AppUserRepository userRepository;
    private final CurrentUser currentUser;

    public DeviceService(
            DeviceRepository deviceRepository,
            AppUserRepository userRepository,
            CurrentUser currentUser) {

        this.deviceRepository = deviceRepository;
        this.userRepository = userRepository;
        this.currentUser = currentUser;
    }

    // Register a device against the authenticated user
    @Transactional
    public DeviceResponse registerDevice(
            DeviceRegistrationRequest request) {

        Long userId = currentUser.getUserId();

        AppUser user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found")
                );

        Device existingDevice = deviceRepository
                .findByToken(request.token())
                .orElse(null);

        if (existingDevice != null) {

            // Prevent ownership changes through registration
            if (!existingDevice.getUser().getId().equals(userId)) {
                throw new DuplicateResourceException(
                        "Device token is already registered"
                );
            }

            existingDevice.refresh(request.platform());

            return DeviceMapper.toResponse(
                    deviceRepository.saveAndFlush(existingDevice)
            );
        }

        Device device = new Device(
                user,
                request.token(),
                request.platform()
        );

        try {
            Device savedDevice = deviceRepository.saveAndFlush(device);
            return DeviceMapper.toResponse(savedDevice);

        } catch (DataIntegrityViolationException ex) {

            // Handle duplicate registrations submitted concurrently
            if (isDuplicateKey(ex)) {
                throw new DuplicateResourceException(
                        "Device token is already registered"
                );
            }

            throw ex;
        }
    }

    // Allow users to remove only their own devices
    @Transactional
    public void removeDevice(Long deviceId) {

        Long userId = currentUser.getUserId();

        Device device = deviceRepository
                .findByIdAndUser_Id(deviceId, userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Device not found")
                );

        deviceRepository.delete(device);
    }

    // Idempotent removal by token also handles registrations predating browser-side ID storage.
    @Transactional
    public void removeOwnToken(String token) {
        Long userId = currentUser.getUserId();
        deviceRepository.findByToken(token)
                .filter(device -> device.getUser().getId().equals(userId))
                .ifPresent(deviceRepository::delete);
    }

    private boolean isDuplicateKey(
            DataIntegrityViolationException exception) {

        return exception.getMostSpecificCause()
                instanceof java.sql.SQLException sqlException
                && sqlException.getErrorCode() == 1062;
    }
}