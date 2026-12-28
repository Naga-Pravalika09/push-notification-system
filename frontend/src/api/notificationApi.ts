import { apiClient } from './apiClient'

import type {
    NotificationResponse,
    NotificationStatus,
    NotificationAcceptedResponse,
    NotificationDetailsResponse,
    TestNotificationRequest,
} from '../types/notification'

import type { PageResponse } from '../types/page'

export interface NotificationFilters {
    userId?: number
    status?: NotificationStatus
    from?: string
    to?: string
    page?: number
    size?: number
}

// Fetch notifications with optional filters and pagination.
export async function getNotifications(
    filters: NotificationFilters = {},
): Promise<PageResponse<NotificationResponse>> {
    const response = await apiClient.get<
        PageResponse<NotificationResponse>
    >('/notifications', {
        params: {
            page: 0,
            size: 10,
            ...filters,
        },
    })

    return response.data
}

// Queue a test notification for asynchronous delivery.
export async function sendTestNotification(
    request: TestNotificationRequest,
): Promise<NotificationAcceptedResponse> {
    const response =
        await apiClient.post<NotificationAcceptedResponse>(
            '/notifications/test',
            request,
        )

    return response.data
}

// Retrieve the latest delivery status and Firebase response.
export async function getNotificationDetails(
    id: number,
): Promise<NotificationDetailsResponse> {
    const response =
        await apiClient.get<NotificationDetailsResponse>(
            `/notifications/${id}`,
        )

    return response.data
}