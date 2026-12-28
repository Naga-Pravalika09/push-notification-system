import axios from 'axios'

// Share backend configuration across all API requests.
export const apiClient = axios.create({
    baseURL: '/api',
    timeout: 10_000,
    headers: {
        Accept: 'application/json',
    },
})