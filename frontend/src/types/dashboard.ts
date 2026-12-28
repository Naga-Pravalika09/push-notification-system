// Dashboard statistics returned by Spring Boot.
export interface DashboardResponse {
    sentToday: number
    failedToday: number
    sentLastSevenDays: number
    failedLastSevenDays: number
}