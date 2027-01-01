package push_notification_system.service;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import push_notification_system.dto.request.PushTemplateRequest;
import push_notification_system.dto.response.PageResponse;
import push_notification_system.dto.response.PushTemplateResponse;
import push_notification_system.entity.PushTemplate;
import push_notification_system.exception.BadRequestException;
import push_notification_system.exception.DuplicateResourceException;
import push_notification_system.exception.ResourceNotFoundException;
import push_notification_system.mapper.PushTemplateMapper;
import push_notification_system.repository.PushTemplateRepository;

import java.util.Map;

@Service
public class PushTemplateService {

    private final PushTemplateRepository templateRepository;
    private final TemplateRenderer templateRenderer;

    public PushTemplateService(
            PushTemplateRepository templateRepository,
            TemplateRenderer templateRenderer) {

        this.templateRepository = templateRepository;
        this.templateRenderer = templateRenderer;
    }

    // Create a reusable notification template
    @Transactional
    public PushTemplateResponse create(
            PushTemplateRequest request) {

        if (templateRepository.existsByNameAndDeletedFalse(request.name())) {
            throw new DuplicateResourceException(
                    "Template name already exists"
            );
        }

        templateRenderer.validateTemplate(
                request.title(),
                request.body(),
                request.linkUrl()
        );

        PushTemplate template = new PushTemplate(
                request.name(),
                request.title(),
                request.body(),
                request.linkUrl()
        );

        return saveTemplate(template);
    }

    // Retrieve active templates with newest records first
    @Transactional(readOnly = true)
    public PageResponse<PushTemplateResponse> getAll(
            int page,
            int size) {

        validatePagination(page, size);

        PageRequest pageable = PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Order.desc("createdAt"),
                        Sort.Order.desc("id")
                )
        );

        Page<PushTemplateResponse> templates =
                templateRepository
                        .findAllByDeletedFalse(pageable)
                        .map(PushTemplateMapper::toResponse);

        return PageResponse.from(templates);
    }

    // Retrieve one active template
    @Transactional(readOnly = true)
    public PushTemplateResponse getById(Long id) {

        return PushTemplateMapper.toResponse(
                findActiveTemplate(id)
        );
    }

    // Update a template without changing historical notifications
    @Transactional
    public PushTemplateResponse update(
            Long id,
            PushTemplateRequest request) {

        PushTemplate template = findActiveTemplate(id);

        if (templateRepository.existsByNameAndDeletedFalseAndIdNot(
                request.name(), id)) {

            throw new DuplicateResourceException(
                    "Template name already exists"
            );
        }

        templateRenderer.validateTemplate(
                request.title(),
                request.body(),
                request.linkUrl()
        );

        template.update(
                request.name(),
                request.title(),
                request.body(),
                request.linkUrl()
        );

        return saveTemplate(template);
    }

    // Preserve historical references through soft deletion
    @Transactional
    public void delete(Long id) {

        PushTemplate template = findActiveTemplate(id);

        template.softDelete();

        templateRepository.save(template);
    }

    private PushTemplate findActiveTemplate(Long id) {

        return templateRepository
                .findByIdAndDeletedFalse(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Template not found"
                        )
                );
    }

    // Enforce bounded pagination
    private void validatePagination(int page, int size) {

        if (page < 0 || page > 1_000_000) {
            throw new BadRequestException(
                    "Invalid pagination",
                    Map.of("page", "Page must be between 0 and 1000000")
            );
        }

        if (size < 1 || size > 100) {
            throw new BadRequestException(
                    "Invalid pagination",
                    Map.of("size", "Size must be between 1 and 100")
            );
        }
    }

    // Let MySQL enforce uniqueness during concurrent requests
    private PushTemplateResponse saveTemplate(
            PushTemplate template) {

        try {
            PushTemplate saved =
                    templateRepository.saveAndFlush(template);

            return PushTemplateMapper.toResponse(saved);

        } catch (DataIntegrityViolationException ex) {

            if (ex.getMostSpecificCause()
                    instanceof java.sql.SQLException sqlException
                    && sqlException.getErrorCode() == 1062) {

                throw new DuplicateResourceException(
                        "Template name already exists"
                );
            }

            throw ex;
        }
    }
}