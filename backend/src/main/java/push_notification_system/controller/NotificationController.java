package push_notification_system.controller;

import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import push_notification_system.dto.request.NotificationRequest;
import push_notification_system.dto.request.TestNotificationRequest;
import push_notification_system.dto.response.NotificationAcceptedResponse;
import push_notification_system.dto.response.NotificationDetailsResponse;
import push_notification_system.dto.response.NotificationResponse;
import push_notification_system.dto.response.PageResponse;
import push_notification_system.enums.NotificationStatus;
import push_notification_system.service.NotificationService;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(
            NotificationService notificationService) {

        this.notificationService = notificationService;
    }

    // Accept notification requests for background processing
    @PostMapping
    public ResponseEntity<NotificationAcceptedResponse> trigger(
            @Valid @RequestBody NotificationRequest request) {

        return ResponseEntity
                .status(HttpStatus.ACCEPTED)
                .body(notificationService.trigger(request));
    }

    // Send a test notification to a user or raw token
    @PostMapping("/test")
    public ResponseEntity<NotificationAcceptedResponse> sendTest(
            @Valid @RequestBody TestNotificationRequest request) {

        return ResponseEntity
                .status(HttpStatus.ACCEPTED)
                .body(notificationService.sendTest(request));
    }

    // Retrieve notification history using optional filters
    @GetMapping
    public ResponseEntity<PageResponse<NotificationResponse>> getHistory(

            @RequestParam(required = false)
            Long userId,

            @RequestParam(required = false)
            NotificationStatus status,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate from,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate to,

            @RequestParam(defaultValue = "0")
            int page,

            @RequestParam(defaultValue = "20")
            int size) {

        return ResponseEntity.ok(
                notificationService.getHistory(
                        userId,
                        status,
                        from,
                        to,
                        page,
                        size
                )
        );
    }

    // Retrieve notification and delivery details
    @GetMapping("/{id}")
    public ResponseEntity<NotificationDetailsResponse> getById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                notificationService.getById(id)
        );
    }
}