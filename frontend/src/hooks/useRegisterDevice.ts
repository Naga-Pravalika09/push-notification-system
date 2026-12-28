import { useMutation } from '@tanstack/react-query'
import { registerDevice } from '../api/deviceApi'
import { generateFcmToken } from '../services/pushNotificationService'

// Generate and persist the browser's registration token.
export function useRegisterDevice() {
    return useMutation({
        mutationFn: async () => {
            const token = await generateFcmToken()

            return registerDevice({
                token,
                platform: 'WEB',
            })
        },
    })
}