package push_notification_system.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import push_notification_system.dto.request.DeviceRegistrationRequest;
import push_notification_system.dto.response.DeviceResponse;
import push_notification_system.service.DeviceService;

@RestController
@RequestMapping("/api/devices")
public class DeviceController {

    private final DeviceService deviceService;

    public DeviceController(DeviceService deviceService) {
        this.deviceService = deviceService;
    }

    // Register or refresh a device token
    @PostMapping
    public ResponseEntity<DeviceResponse> registerDevice(
            @Valid @RequestBody DeviceRegistrationRequest request) {

        DeviceResponse response =
                deviceService.registerDevice(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @DeleteMapping("/by-token")
    public ResponseEntity<Void> removeOwnToken(@Valid @RequestBody DeviceRegistrationRequest request) {
        deviceService.removeOwnToken(request.token());
        return ResponseEntity.noContent().build();
    }

    // Remove a device owned by the caller
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> removeDevice(
            @PathVariable Long id) {

        deviceService.removeDevice(id);

        return ResponseEntity.noContent().build();
    }
}