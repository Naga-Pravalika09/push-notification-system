import { QueryClient } from '@tanstack/react-query'
import axios from 'axios'

// Configure shared caching and retry behaviour.
export const queryClient = new QueryClient({
    defaultOptions: {
        queries: {
            staleTime: 30_000,
            refetchOnWindowFocus: true,

            retry: (failureCount, error) => {
                if (axios.isAxiosError(error)) {
                    const status = error.response?.status

                    if (status && status >= 400 && status < 500) {
                        return false
                    }
                }

                return failureCount < 2
            },
        },

        mutations: {
            retry: false,
        },
    },
})