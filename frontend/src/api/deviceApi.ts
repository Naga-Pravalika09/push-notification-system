import { apiClient } from './apiClient'

import type {
    DeviceResponse,
    RegisterDeviceRequest,
} from '../types/device'

// Register the current browser with the backend.
export async function registerDevice(
    request: RegisterDeviceRequest,
    bearer?: string,
): Promise<DeviceResponse> {
    const response = await apiClient.post<DeviceResponse>(
        '/devices',
        request,
        bearer ? { headers: { Authorization: `Bearer ${bearer}` } } : undefined,
    )

    return response.data
}

// Remove a registered device.
export async function removeDevice(
    deviceId: number,
    bearer?: string,
): Promise<void> {
    await apiClient.delete(`/devices/${deviceId}`, bearer ? { headers: { Authorization: `Bearer ${bearer}` } } : undefined)
}

export async function removeDeviceByToken(token: string, bearer: string): Promise<void> {
    await apiClient.delete('/devices/by-token', {
        data: { token, platform: 'WEB' },
        headers: { Authorization: `Bearer ${bearer}` },
    })
}
