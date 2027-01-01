import { useMutation } from '@tanstack/react-query'
import { useAuth } from './useAuth'
import { reconcileBrowserRegistration } from '../services/browserRegistration'

// Generate and persist the browser's registration token.
export function useRegisterDevice() {
    const { user } = useAuth()
    return useMutation({
        mutationFn: async () => {
            if (!user) throw new Error('Sign in again.')
            const result = await reconcileBrowserRegistration(user, true)
            if (!result) throw new Error('Unable to register browser.')
            return result
        },
    })
}