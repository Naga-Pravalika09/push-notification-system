package push_notification_system.dto.response;

// Aggregated notification statistics for the dashboard
public record DashboardResponse(
        long sentToday,
        long failedToday,
        long sentLastSevenDays,
        long failedLastSevenDays
) {
}