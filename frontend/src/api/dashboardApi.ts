import { apiClient } from './apiClient'
import type { DashboardResponse } from '../types/dashboard'

// Fetch aggregated delivery statistics.
export async function getDashboard(): Promise<DashboardResponse> {
    const response = await apiClient.get<DashboardResponse>(
        '/dashboard',
    )

    return response.data
}
