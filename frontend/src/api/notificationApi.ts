import { apiClient } from './apiClient'

import type {
    NotificationResponse,
    NotificationStatus,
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