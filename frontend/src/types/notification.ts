export type NotificationStatus = 'QUEUED' | 'SENT' | 'FAILED'

// Notification summary used by dashboard and history.
export interface NotificationResponse {
    id: number
    userId: number | null
    templateId: number | null
    renderedTitle: string
    renderedBody: string
    renderedLink: string | null
    status: NotificationStatus
    attempts: number
    lastError: string | null
    createdAt: string
    sentAt: string | null
}