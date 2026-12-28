import { useQuery } from '@tanstack/react-query'
import { getNotifications } from '../api/notificationApi'
import type { NotificationFilters } from '../api/notificationApi'
import { useAuth } from './useAuth'

// Cache notification results separately for each filter.
export function useNotifications(
    filters: NotificationFilters,
    refreshInterval: number | false = false,
) {
    const { isAuthenticated } = useAuth()

    return useQuery({
        queryKey: ['notifications', filters],
        queryFn: () => getNotifications(filters),
        enabled: isAuthenticated,
        refetchInterval: refreshInterval,
    })
}