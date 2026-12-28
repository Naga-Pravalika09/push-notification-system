import { apiClient } from './apiClient'
import type { CurrentUserResponse } from '../types/user'

// Retrieve the authenticated user's database profile.
export async function getCurrentUser(): Promise<CurrentUserResponse> {
    const response =
        await apiClient.get<CurrentUserResponse>('/me')

    return response.data
}