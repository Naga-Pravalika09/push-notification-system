import { useQuery } from '@tanstack/react-query'
import { getDashboard } from '../api/dashboardApi'
import { useAuth } from './useAuth'

// Refresh dashboard statistics every 30 seconds.
export function useDashboard() {
    const { isAuthenticated } = useAuth()

    return useQuery({
        queryKey: ['dashboard'],
        queryFn: getDashboard,
        enabled: isAuthenticated,
        refetchInterval: 30_000,
    })
}