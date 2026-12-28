import axios from 'axios'

export const apiClient = axios.create({
    baseURL: '/api',
    timeout: 10_000,
    headers: {
        Accept: 'application/json',
    },
})

// Attach or remove the current authentication token.
export function setAuthToken(token: string | null) {
    if (token) {
        apiClient.defaults.headers.common.Authorization =
            `Bearer ${token}`
    } else {
        delete apiClient.defaults.headers.common.Authorization
    }
}