import {
    useMutation,
    useQueryClient,
} from '@tanstack/react-query'

import { sendTestNotification } from '../api/notificationApi'

export function useSendNotification() {
    const queryClient = useQueryClient()

    return useMutation({
        mutationFn: sendTestNotification,

        // Prevent automatic duplicate notification submissions.
        retry: false,

        onSuccess: () => {
            void queryClient.invalidateQueries({
                queryKey: ['notifications'],
            })

            void queryClient.invalidateQueries({
                queryKey: ['dashboard'],
            })
        },
    })
}