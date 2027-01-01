import { useEffect } from 'react'
import { notifications } from '@mantine/notifications'
import { localAuthMode } from '../config/firebase'
import { useAuth } from './useAuth'
import { reconcileBrowserRegistration } from '../services/browserRegistration'

export function useBrowserRegistration() {
    const { user } = useAuth()
    useEffect(() => {
        if (!user || localAuthMode) return
        let active = true
        const refresh = () => {
            if (!active || document.visibilityState !== 'visible') return
            void reconcileBrowserRegistration(user).catch(() => {
                if (active) notifications.show({ id: 'registration-sync', color: 'yellow',
                    title: 'Notification registration needs attention', message: 'Open Devices to retry browser registration.' })
            })
        }
        refresh()
        document.addEventListener('visibilitychange', refresh)
        const timer = window.setInterval(refresh, 12 * 60 * 60 * 1000)
        return () => {
            active = false
            document.removeEventListener('visibilitychange', refresh)
            window.clearInterval(timer)
        }
    }, [user])
}
