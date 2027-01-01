package push_notification_system.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import push_notification_system.dto.request.PushTemplateRequest;
import push_notification_system.entity.PushTemplate;
import push_notification_system.exception.BadRequestException;
import push_notification_system.exception.DuplicateResourceException;
import push_notification_system.exception.ResourceNotFoundException;
import push_notification_system.repository.PushTemplateRepository;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PushTemplateServiceTest {

    @Mock
    private PushTemplateRepository templateRepository;

    @Mock
    private TemplateRenderer templateRenderer;

    @InjectMocks
    private PushTemplateService templateService;

    private final PushTemplateRequest request =
            new PushTemplateRequest(
                    "order-shipped",
                    "Order {{orderId}} shipped",
                    "Your order will arrive by {{eta}}",
                    null
            );

    // Create a reusable test template.
    private PushTemplate createTemplate() {

        return new PushTemplate(
                request.name(),
                request.title(),
                request.body(),
                request.linkUrl()
        );
    }

    @Test
    void shouldCreateTemplateSuccessfully() {

        when(templateRepository.existsByNameAndDeletedFalse(request.name()))
                .thenReturn(false);

        when(templateRepository.saveAndFlush(any(PushTemplate.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = templateService.create(request);

        assertNotNull(response);
        assertEquals(request.name(), response.name());
        assertEquals(request.title(), response.title());
        assertEquals(request.body(), response.body());
        assertNull(response.linkUrl());

        verify(templateRenderer).validateTemplate(
                request.title(),
                request.body(),
                request.linkUrl()
        );

        verify(templateRepository)
                .saveAndFlush(any(PushTemplate.class));
    }

    @Test
    void shouldRejectDuplicateTemplateName() {

        when(templateRepository.existsByNameAndDeletedFalse(request.name()))
                .thenReturn(true);

        var exception = assertThrows(
                DuplicateResourceException.class,
                () -> templateService.create(request)
        );

        assertEquals(
                "Template name already exists",
                exception.getMessage()
        );

        verifyNoInteractions(templateRenderer);

        verify(templateRepository, never())
                .saveAndFlush(any(PushTemplate.class));
    }

    @Test
    void shouldRetrieveTemplateById() {

        PushTemplate template = createTemplate();

        when(templateRepository.findByIdAndDeletedFalse(1L))
                .thenReturn(Optional.of(template));

        var response = templateService.getById(1L);

        assertEquals(request.name(), response.name());
        assertEquals(request.title(), response.title());
        assertEquals(request.body(), response.body());
    }

    @Test
    void shouldRejectMissingTemplate() {

        when(templateRepository.findByIdAndDeletedFalse(99L))
                .thenReturn(Optional.empty());

        var exception = assertThrows(
                ResourceNotFoundException.class,
                () -> templateService.getById(99L)
        );

        assertEquals("Template not found", exception.getMessage());
    }

    @Test
    void shouldUpdateTemplateSuccessfully() {

        PushTemplate template = createTemplate();

        PushTemplateRequest updatedRequest =
                new PushTemplateRequest(
                        "payment-success",
                        "Payment successful",
                        "Hi {{name}}, payment received",
                        null
                );

        when(templateRepository.findByIdAndDeletedFalse(1L))
                .thenReturn(Optional.of(template));

        when(templateRepository.existsByNameAndDeletedFalseAndIdNot(
                updatedRequest.name(), 1L))
                .thenReturn(false);

        when(templateRepository.saveAndFlush(template))
                .thenReturn(template);

        var response = templateService.update(1L, updatedRequest);

        assertEquals(updatedRequest.name(), response.name());
        assertEquals(updatedRequest.title(), response.title());
        assertEquals(updatedRequest.body(), response.body());

        verify(templateRenderer).validateTemplate(
                updatedRequest.title(),
                updatedRequest.body(),
                updatedRequest.linkUrl()
        );

        verify(templateRepository).saveAndFlush(template);
    }

    @Test
    void shouldRejectDuplicateNameDuringUpdate() {

        when(templateRepository.findByIdAndDeletedFalse(1L))
                .thenReturn(Optional.of(createTemplate()));

        when(templateRepository.existsByNameAndDeletedFalseAndIdNot(
                request.name(), 1L))
                .thenReturn(true);

        assertThrows(
                DuplicateResourceException.class,
                () -> templateService.update(1L, request)
        );

        verify(templateRepository, never())
                .saveAndFlush(any(PushTemplate.class));
    }

    @Test
    void shouldSoftDeleteTemplate() {

        PushTemplate template = createTemplate();

        when(templateRepository.findByIdAndDeletedFalse(1L))
                .thenReturn(Optional.of(template));

        templateService.delete(1L);

        // Preserve historical notification references.
        assertTrue(template.isDeleted());

        verify(templateRepository).save(template);
        verify(templateRepository, never()).delete(template);
    }

    @Test
    void shouldRejectDeletionOfMissingTemplate() {

        when(templateRepository.findByIdAndDeletedFalse(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> templateService.delete(99L)
        );

        verify(templateRepository, never())
                .save(any(PushTemplate.class));
    }

    @Test
    void shouldReturnPaginatedTemplates() {

        PushTemplate template = createTemplate();

        PageRequest pageable = PageRequest.of(
                0,
                10,
                Sort.by(
                        Sort.Order.desc("createdAt"),
                        Sort.Order.desc("id")
                )
        );

        var page = new PageImpl<>(
                List.of(template),
                pageable,
                1
        );

        when(templateRepository.findAllByDeletedFalse(pageable))
                .thenReturn(page);

        var response = templateService.getAll(0, 10);

        assertEquals(1, response.content().size());

        assertEquals(
                request.name(),
                response.content().getFirst().name()
        );

        verify(templateRepository)
                .findAllByDeletedFalse(pageable);
    }

    @ParameterizedTest
    @CsvSource({
            "-1, 10",
            "1000001, 10",
            "0, 0",
            "0, 101"
    })
    void shouldRejectInvalidPagination(int page, int size) {

        // Check the pagination boundaries.
        assertThrows(
                BadRequestException.class,
                () -> templateService.getAll(page, size)
        );

        verifyNoInteractions(templateRepository);
    }

    @Test
    void shouldHandleConcurrentDuplicateCreation() {

        when(templateRepository.existsByNameAndDeletedFalse(request.name()))
                .thenReturn(false);

        SQLException sqlException = new SQLException(
                "Duplicate entry",
                "23000",
                1062
        );

        when(templateRepository.saveAndFlush(any(PushTemplate.class)))
                .thenThrow(new DataIntegrityViolationException(
                        "Duplicate template",
                        sqlException
                ));

        assertThrows(
                DuplicateResourceException.class,
                () -> templateService.create(request)
        );
    }

    @Test
    void shouldPropagateUnexpectedDatabaseException() {

        when(templateRepository.existsByNameAndDeletedFalse(request.name()))
                .thenReturn(false);

        var databaseError = new DataIntegrityViolationException(
                "Unexpected database error"
        );

        when(templateRepository.saveAndFlush(any(PushTemplate.class)))
                .thenThrow(databaseError);

        var exception = assertThrows(
                DataIntegrityViolationException.class,
                () -> templateService.create(request)
        );

        assertSame(databaseError, exception);
    }
}