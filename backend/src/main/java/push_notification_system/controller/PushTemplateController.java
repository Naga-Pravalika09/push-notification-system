package push_notification_system.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import push_notification_system.dto.request.PushTemplateRequest;
import push_notification_system.dto.response.PageResponse;
import push_notification_system.dto.response.PushTemplateResponse;
import push_notification_system.service.PushTemplateService;

@RestController
@RequestMapping("/api/push-templates")
public class PushTemplateController {

    private final PushTemplateService templateService;

    public PushTemplateController(
            PushTemplateService templateService) {

        this.templateService = templateService;
    }

    // Create a new template
    @PostMapping
    public ResponseEntity<PushTemplateResponse> create(
            @Valid @RequestBody PushTemplateRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(templateService.create(request));
    }

    // List templates with pagination
    @GetMapping
    public ResponseEntity<PageResponse<PushTemplateResponse>> getAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return ResponseEntity.ok(
                templateService.getAll(page, size)
        );
    }

    // Retrieve one template
    @GetMapping("/{id}")
    public ResponseEntity<PushTemplateResponse> getById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                templateService.getById(id)
        );
    }

    // Replace an existing template
    @PutMapping("/{id}")
    public ResponseEntity<PushTemplateResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody PushTemplateRequest request) {

        return ResponseEntity.ok(
                templateService.update(id, request)
        );
    }

    // Soft-delete a template
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable Long id) {

        templateService.delete(id);

        return ResponseEntity.noContent().build();
    }
}