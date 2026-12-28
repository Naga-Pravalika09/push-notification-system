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
// Request accepted by the test notification endpoint.
export interface TestNotificationRequest {
    userId?: number
    token?: string
    template?: string
    variables?: Record<string, string>
    title?: string
    body?: string
    linkUrl?: string
}

// Immediate response after a notification is queued.
export interface NotificationAcceptedResponse {
    id: number
    status: NotificationStatus
}

// Delivery result for an individual device.
export interface NotificationDeliveryResponse {
    deviceId: number | null
    status: NotificationStatus
    attempts: number
    fcmMessageId: string | null
    lastError: string | null
    sentAt: string | null
}

export interface NotificationDetailsResponse
    extends NotificationResponse {
    deliveries: NotificationDeliveryResponse[]
}