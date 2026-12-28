import { useEffect } from 'react'

import {
    listenForMessages,
} from '../services/pushNotificationService'

// Keep the Firebase listener active across route changes.
export function useForegroundNotifications() {
    useEffect(() => {
        let active = true
        let unsubscribe: (() => void) | undefined

        listenForMessages()
            .then((stopListening) => {
                if (active) {
                    unsubscribe = stopListening
                } else {
                    stopListening()
                }
            })
            .catch(() => {
                console.warn('Foreground messaging is unavailable.')
            })

        return () => {
            active = false
            unsubscribe?.()
        }
    }, [])
}