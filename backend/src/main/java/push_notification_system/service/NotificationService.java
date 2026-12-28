package push_notification_system.service;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import push_notification_system.dto.request.NotificationRequest;
import push_notification_system.dto.request.TestNotificationRequest;
import push_notification_system.dto.response.NotificationAcceptedResponse;
import push_notification_system.dto.response.NotificationDetailsResponse;
import push_notification_system.dto.response.NotificationResponse;
import push_notification_system.dto.response.PageResponse;
import push_notification_system.dto.response.RenderedNotification;
import push_notification_system.entity.AppUser;
import push_notification_system.entity.Device;
import push_notification_system.entity.Notification;
import push_notification_system.entity.NotificationDelivery;
import push_notification_system.entity.PushTemplate;
import push_notification_system.enums.NotificationStatus;
import push_notification_system.exception.BadRequestException;
import push_notification_system.exception.ResourceNotFoundException;
import push_notification_system.mapper.NotificationMapper;
import push_notification_system.repository.AppUserRepository;
import push_notification_system.repository.DeviceRepository;
import push_notification_system.repository.NotificationDeliveryRepository;
import push_notification_system.repository.NotificationRepository;
import push_notification_system.repository.PushTemplateRepository;
import push_notification_system.specification.NotificationSpecification;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    private final NotificationDeliveryRepository deliveryRepository;

    private final AppUserRepository userRepository;

    private final DeviceRepository deviceRepository;

    private final PushTemplateRepository templateRepository;

    private final TemplateRenderer templateRenderer;

    public NotificationService(
            NotificationRepository notificationRepository,
            NotificationDeliveryRepository deliveryRepository,
            AppUserRepository userRepository,
            DeviceRepository deviceRepository,
            PushTemplateRepository templateRepository,
            TemplateRenderer templateRenderer) {

        this.notificationRepository = notificationRepository;
        this.deliveryRepository = deliveryRepository;
        this.userRepository = userRepository;
        this.deviceRepository = deviceRepository;
        this.templateRepository = templateRepository;
        this.templateRenderer = templateRenderer;
    }

    // Accept notification requests from external services
    @Transactional
    public NotificationAcceptedResponse trigger(
            NotificationRequest request) {

        AppUser user = findUser(request.userId());

        PushTemplate template = findTemplate(request.template());

        RenderedNotification content = templateRenderer.render(
                template.getTitle(),
                template.getBody(),
                template.getLinkUrl(),
                request.variables()
        );

        return createNotification(
                user,
                template,
                request.variables(),
                content,
                null
        );
    }

    // Support both registered users and raw test tokens
    @Transactional
    public NotificationAcceptedResponse sendTest(
            TestNotificationRequest request) {

        validateTestRequest(request);

        AppUser user = request.userId() == null
                ? null
                : findUser(request.userId());

        PushTemplate template = null;

        RenderedNotification content;

        if (request.template() != null) {

            template = findTemplate(request.template());

            content = templateRenderer.render(
                    template.getTitle(),
                    template.getBody(),
                    template.getLinkUrl(),
                    request.variables()
            );

        } else {

            content = templateRenderer.render(
                    request.title(),
                    request.body(),
                    request.linkUrl(),
                    request.variables()
            );
        }

        return createNotification(
                user,
                template,
                request.variables(),
                content,
                request.token()
        );
    }

    // Persist the notification and its jobs atomically
    private NotificationAcceptedResponse createNotification(
            AppUser user,
            PushTemplate template,
            Map<String, String> variables,
            RenderedNotification content,
            String rawToken) {

        Notification notification = new Notification(
                user,
                template,
                variables,
                content.title(),
                content.body(),
                content.linkUrl()
        );

        Notification saved =
                notificationRepository.save(notification);

        // Raw-token tests require one delivery job
        if (rawToken != null) {

            NotificationDelivery delivery =
                    NotificationDelivery.forRawToken(
                            saved,
                            rawToken
                    );

            deliveryRepository.save(delivery);

            return NotificationMapper.toAcceptedResponse(saved);
        }

        List<Device> devices =
                deviceRepository.findAllByUser_Id(user.getId());

        // Preserve failed notifications for users without devices
        if (devices.isEmpty()) {

            saved.markFailed(
                    "No registered devices found for this user",
                    0
            );

            return NotificationMapper.toAcceptedResponse(saved);
        }

        // Create one independent job for each registered device
        List<NotificationDelivery> deliveries = devices.stream()
                .map(device ->
                        NotificationDelivery.forDevice(
                                saved,
                                device
                        )
                )
                .toList();

        deliveryRepository.saveAll(deliveries);

        return NotificationMapper.toAcceptedResponse(saved);
    }

    // Retrieve paginated notification history
    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> getHistory(
            Long userId,
            NotificationStatus status,
            LocalDate from,
            LocalDate to,
            int page,
            int size) {

        validateHistoryFilters(userId, from, to, page, size);

        Instant start = from == null
                ? null
                : from.atStartOfDay(ZoneOffset.UTC).toInstant();

        Instant endExclusive = to == null
                ? null
                : to.plusDays(1)
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant();

        PageRequest pageable = PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Order.desc("createdAt"),
                        Sort.Order.desc("id")
                )
        );

        var specification = NotificationSpecification.filter(
                userId,
                status,
                start,
                endExclusive
        );

        var notifications = notificationRepository
                .findAll(specification, pageable)
                .map(NotificationMapper::toResponse);

        return PageResponse.from(notifications);
    }

    // Retrieve notification details with individual delivery outcomes
    @Transactional(readOnly = true)
    public NotificationDetailsResponse getById(Long id) {

        Notification notification = notificationRepository
                .findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Notification not found"
                        )
                );

        List<NotificationDelivery> deliveries =
                deliveryRepository
                        .findAllByNotification_IdOrderByIdAsc(id);

        return NotificationMapper.toDetailsResponse(
                notification,
                deliveries
        );
    }

    private AppUser findUser(Long userId) {

        return userRepository.findById(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found"
                        )
                );
    }

    private PushTemplate findTemplate(String name) {

        return templateRepository
                .findByNameAndDeletedFalse(name)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Template not found"
                        )
                );
    }

    // Require exactly one recipient and one message source
    private void validateTestRequest(
            TestNotificationRequest request) {

        boolean hasUser = request.userId() != null;
        boolean hasToken = request.token() != null;

        if (hasUser == hasToken) {
            throw new BadRequestException(
                    "Invalid notification target",
                    Map.of(
                            "target",
                            "Provide either userId or token"
                    )
            );
        }

        boolean hasTemplate = request.template() != null;

        boolean hasCustomContent =
                request.title() != null
                        || request.body() != null
                        || request.linkUrl() != null;

        if (hasTemplate && request.template().isBlank()) {
            throw new BadRequestException(
                    "Invalid template",
                    Map.of("template", "Template cannot be blank")
            );
        }

        if (hasTemplate && hasCustomContent) {
            throw new BadRequestException(
                    "Invalid message source",
                    Map.of(
                            "message",
                            "Choose either a template or custom content"
                    )
            );
        }

        if (!hasTemplate) {

            if (request.title() == null
                    || request.title().isBlank()) {

                throw new BadRequestException(
                        "Invalid custom notification",
                        Map.of("title", "Title is required")
                );
            }

            if (request.body() == null
                    || request.body().isBlank()) {

                throw new BadRequestException(
                        "Invalid custom notification",
                        Map.of("body", "Body is required")
                );
            }
        }
    }

    // Reject invalid history filters and pagination values
    private void validateHistoryFilters(
            Long userId,
            LocalDate from,
            LocalDate to,
            int page,
            int size) {

        if (userId != null && userId <= 0) {
            throw new BadRequestException(
                    "Invalid user ID",
                    Map.of("userId", "Must be positive")
            );
        }

        if (from != null && to != null && from.isAfter(to)) {
            throw new BadRequestException(
                    "Invalid date range",
                    Map.of(
                            "from",
                            "Start date cannot be after end date"
                    )
            );
        }

        if (from != null && (
                from.getYear() < 1970
                        || from.getYear() > 2038)) {

            throw new BadRequestException(
                    "Invalid start date",
                    Map.of("from", "Outside supported timestamp range")
            );
        }

        if (to != null && (
                to.getYear() < 1970
                        || to.getYear() > 2038)) {

            throw new BadRequestException(
                    "Invalid end date",
                    Map.of("to", "Outside supported timestamp range")
            );
        }

        if (page < 0 || page > 1_000_000) {
            throw new BadRequestException(
                    "Invalid page number",
                    Map.of("page", "Page must be between 0 and 1000000")
            );
        }

        if (size < 1 || size > 100) {
            throw new BadRequestException(
                    "Invalid page size",
                    Map.of("size", "Size must be between 1 and 100")
            );
        }
    }
}