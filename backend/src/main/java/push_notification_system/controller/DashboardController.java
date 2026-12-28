package push_notification_system.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import push_notification_system.dto.response.DashboardResponse;
import push_notification_system.service.DashboardService;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(
            DashboardService dashboardService) {

        this.dashboardService = dashboardService;
    }

    // Return notification statistics for the dashboard
    @GetMapping
    public ResponseEntity<DashboardResponse> getStatistics() {

        return ResponseEntity.ok(
                dashboardService.getStatistics()
        );
    }
}