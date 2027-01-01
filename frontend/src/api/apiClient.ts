import axios from 'axios'
import { getSessionUser } from '../config/authSession'

export const apiClient = axios.create({
    baseURL: '/api',
    timeout: 15_000,
    headers: {
        Accept: 'application/json',
    },
})

// Attach a valid Firebase ID token to every API request.
apiClient.interceptors.request.use(async (config) => {
    const user = getSessionUser()

    if (user && !config.headers.has('Authorization')) {
        const token = await user.getIdToken()

        config.headers.set(
            'Authorization',
            `Bearer ${token}`,
        )
    }

    return config
})