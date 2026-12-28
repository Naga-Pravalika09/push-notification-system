import { useQuery } from '@tanstack/react-query'
import { getNotificationDetails } from '../api/notificationApi'

export function useNotificationDetails(
    id: number,
    trackingUntil: number,
) {
    return useQuery({
        queryKey: ['notification-details', id],

        queryFn: () => getNotificationDetails(id),

        staleTime: 0,

        retry: 1,

        // Poll while queued and stop after the tracking deadline.
        refetchInterval: (query) => {
            const status = query.state.data?.status

            if (status === 'SENT' || status === 'FAILED') {
                return false
            }

            if (Date.now() >= trackingUntil) {
                return false
            }

            return 2000
        },
    })
}