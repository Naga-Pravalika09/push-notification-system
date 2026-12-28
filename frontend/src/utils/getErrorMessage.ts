import axios from 'axios'

// Convert API failures into readable messages.
export function getErrorMessage(error: unknown): string {
    if (axios.isAxiosError(error)) {
        if (error.response?.status === 401) {
            return 'Your session is invalid or expired. Please sign in again.'
        }

        if (error.response?.status === 403) {
            return 'You do not have permission to access this resource.'
        }

        if (!error.response) {
            return 'Unable to connect to the server.'
        }

        return error.response.data?.message ?? 'Request failed.'
    }

    return 'Something went wrong. Please try again.'
}