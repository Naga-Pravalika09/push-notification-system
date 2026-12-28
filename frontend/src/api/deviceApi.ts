import { apiClient } from './apiClient'

import type {
    DeviceResponse,
    RegisterDeviceRequest,
} from '../types/device'

// Register the current browser with the backend.
export async function registerDevice(
    request: RegisterDeviceRequest,
): Promise<DeviceResponse> {
    const response = await apiClient.post<DeviceResponse>(
        '/devices',
        request,
    )

    return response.data
}

// Remove a registered device.
export async function removeDevice(
    deviceId: number,
): Promise<void> {
    await apiClient.delete(`/devices/${deviceId}`)
}