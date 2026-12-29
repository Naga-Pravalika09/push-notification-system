package push_notification_system.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import push_notification_system.dto.request.DeviceRegistrationRequest;
import push_notification_system.entity.AppUser;
import push_notification_system.entity.Device;
import push_notification_system.enums.DevicePlatform;
import push_notification_system.exception.DuplicateResourceException;
import push_notification_system.exception.ResourceNotFoundException;
import push_notification_system.repository.AppUserRepository;
import push_notification_system.repository.DeviceRepository;
import push_notification_system.security.CurrentUser;

import java.sql.SQLException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DeviceServiceTest {

    @Mock
    private DeviceRepository deviceRepository;

    @Mock
    private AppUserRepository userRepository;

    @Mock
    private CurrentUser currentUser;

    @Mock
    private AppUser user;

    @InjectMocks
    private DeviceService deviceService;

    private static final Long USER_ID = 45L;
    private static final String TOKEN = "test-device-token";

    private DeviceRegistrationRequest request;

    @BeforeEach
    void setUp() {

        // Simulate the authenticated user.
        when(currentUser.getUserId()).thenReturn(USER_ID);

        request = new DeviceRegistrationRequest(
                TOKEN,
                DevicePlatform.WEB
        );
    }

    @Test
    void shouldRegisterNewDevice() {

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(user));

        when(user.getId()).thenReturn(USER_ID);

        when(deviceRepository.findByToken(TOKEN))
                .thenReturn(Optional.empty());

        when(deviceRepository.saveAndFlush(any(Device.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = deviceService.registerDevice(request);

        assertNotNull(response);
        assertEquals(USER_ID, response.userId());
        assertEquals(DevicePlatform.WEB, response.platform());

        verify(deviceRepository).saveAndFlush(any(Device.class));
    }

    @Test
    void shouldRejectRegistrationWhenUserDoesNotExist() {

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.empty());

        var exception = assertThrows(
                ResourceNotFoundException.class,
                () -> deviceService.registerDevice(request)
        );

        assertEquals("User not found", exception.getMessage());

        verifyNoInteractions(deviceRepository);
    }

    @Test
    void shouldRefreshExistingDeviceForSameUser() {

        Device existingDevice = new Device(
                user,
                TOKEN,
                DevicePlatform.WEB
        );

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(user));

        when(user.getId()).thenReturn(USER_ID);

        when(deviceRepository.findByToken(TOKEN))
                .thenReturn(Optional.of(existingDevice));

        when(deviceRepository.saveAndFlush(existingDevice))
                .thenReturn(existingDevice);

        var response = deviceService.registerDevice(request);

        assertNotNull(response);
        assertEquals(USER_ID, response.userId());
        assertEquals(DevicePlatform.WEB, response.platform());

        // Reuse the existing device record.
        verify(deviceRepository).saveAndFlush(same(existingDevice));
    }

    @Test
    void shouldRejectDeviceOwnedByAnotherUser() {

        AppUser anotherUser = mock(AppUser.class);

        when(anotherUser.getId()).thenReturn(46L);

        Device existingDevice = new Device(
                anotherUser,
                TOKEN,
                DevicePlatform.WEB
        );

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(user));

        when(deviceRepository.findByToken(TOKEN))
                .thenReturn(Optional.of(existingDevice));

        var exception = assertThrows(
                DuplicateResourceException.class,
                () -> deviceService.registerDevice(request)
        );

        assertEquals(
                "Device token is already registered",
                exception.getMessage()
        );

        verify(deviceRepository, never())
                .saveAndFlush(any(Device.class));
    }

    @Test
    void shouldHandleConcurrentDuplicateRegistration() {

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(user));

        when(deviceRepository.findByToken(TOKEN))
                .thenReturn(Optional.empty());

        // Simulate MySQL duplicate key error.
        SQLException sqlException = new SQLException(
                "Duplicate entry",
                "23000",
                1062
        );

        when(deviceRepository.saveAndFlush(any(Device.class)))
                .thenThrow(new DataIntegrityViolationException(
                        "Duplicate token",
                        sqlException
                ));

        assertThrows(
                DuplicateResourceException.class,
                () -> deviceService.registerDevice(request)
        );
    }

    @Test
    void shouldPropagateUnexpectedDatabaseException() {

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(user));

        when(deviceRepository.findByToken(TOKEN))
                .thenReturn(Optional.empty());

        var databaseError = new DataIntegrityViolationException(
                "Unexpected database error"
        );

        when(deviceRepository.saveAndFlush(any(Device.class)))
                .thenThrow(databaseError);

        var exception = assertThrows(
                DataIntegrityViolationException.class,
                () -> deviceService.registerDevice(request)
        );

        assertSame(databaseError, exception);
    }

    @Test
    void shouldRemoveOwnedDevice() {

        Device device = new Device(
                user,
                TOKEN,
                DevicePlatform.WEB
        );

        when(deviceRepository.findByIdAndUser_Id(3L, USER_ID))
                .thenReturn(Optional.of(device));

        deviceService.removeDevice(3L);

        verify(deviceRepository).delete(device);
    }

    @Test
    void shouldRejectRemovalOfUnknownOrUnownedDevice() {

        when(deviceRepository.findByIdAndUser_Id(99L, USER_ID))
                .thenReturn(Optional.empty());

        var exception = assertThrows(
                ResourceNotFoundException.class,
                () -> deviceService.removeDevice(99L)
        );

        assertEquals("Device not found", exception.getMessage());

        verify(deviceRepository, never()).delete(any(Device.class));
    }
}