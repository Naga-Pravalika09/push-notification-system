package push_notification_system.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import push_notification_system.dto.response.CurrentUserResponse;
import push_notification_system.entity.AppUser;
import push_notification_system.repository.AppUserRepository;
import push_notification_system.security.CurrentUser;

@RestController
@RequestMapping("/api/me")
public class CurrentUserController {

    private final CurrentUser currentUser;
    private final AppUserRepository appUserRepository;

    public CurrentUserController(
            CurrentUser currentUser,
            AppUserRepository appUserRepository) {

        this.currentUser = currentUser;
        this.appUserRepository = appUserRepository;
    }

    @GetMapping
    public ResponseEntity<CurrentUserResponse> getCurrentUser(
            Authentication authentication) {

        // Read the user ID from the verified JWT.
        Long userId = currentUser.getUserId();

        AppUser user = appUserRepository.findById(userId)
                .orElseThrow(() ->
                        new AccessDeniedException(
                                "Application user not found"
                        )
                );

        // Confirm the authenticated role matches the database.
        boolean roleMatches = authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals(
                                "ROLE_" + user.getRole().name()
                        )
                );

        if (!roleMatches) {
            throw new AccessDeniedException(
                    "User role does not match"
            );
        }

        CurrentUserResponse response =
                new CurrentUserResponse(
                        user.getId(),
                        user.getName(),
                        user.getEmail(),
                        user.getRole()
                );

        return ResponseEntity.ok(response);
    }
}