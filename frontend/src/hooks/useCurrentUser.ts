import { useQuery } from '@tanstack/react-query'
import { getCurrentUser } from '../api/userApi'
import { useAuth } from './useAuth'

// Keep each authenticated user's profile in a separate cache.
export function useCurrentUser() {
    const { user } = useAuth()

    return useQuery({
        queryKey: ['current-user', user?.uid],
        queryFn: getCurrentUser,
        enabled: Boolean(user),
        staleTime: 60_000,
        retry: false,
    })
}