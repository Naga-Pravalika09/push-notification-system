export type DevicePlatform = 'WEB' | 'ANDROID' | 'IOS'

export interface RegisterDeviceRequest {
    token: string
    platform: DevicePlatform
}

export interface DeviceResponse {
    id: number
    userId: number
    platform: DevicePlatform
    createdAt: string
    lastSeenAt: string
}