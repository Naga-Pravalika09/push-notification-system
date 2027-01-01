import {
    getMessaging,
    deleteToken,
    getToken,
    isSupported,
    onMessage,
} from 'firebase/messaging'

import {
    firebaseApp,
    localAuthMode,
    firebaseConfig,
    vapidKey,
} from '../config/firebase'

// Register the Firebase background service worker.
async function registerServiceWorker() {
    const params = new URLSearchParams({
        apiKey: firebaseConfig.apiKey,
        projectId: firebaseConfig.projectId,
        messagingSenderId: firebaseConfig.messagingSenderId,
        appId: firebaseConfig.appId,
    })

    await navigator.serviceWorker.register(
        `/firebase-messaging-sw.js?${params.toString()}`,
    )

    return navigator.serviceWorker.ready
}

// Request permission and generate a browser FCM token.
export async function generateFcmToken(interactive = true): Promise<string> {
    if (localAuthMode) {
        const key = 'push-local-mock-token'
        const existing = localStorage.getItem(key)
        if (existing) return existing
        const token = 'mock-browser-' + crypto.randomUUID()
        localStorage.setItem(key, token)
        return token
    }
    if (!firebaseApp) throw new Error('Firebase messaging is not configured.')
    if (
        !('Notification' in window) ||
        !('serviceWorker' in navigator)
    ) {
        throw new Error(
            'This browser does not support push notifications.',
        )
    }

    if (!vapidKey) {
        throw new Error('Firebase VAPID key is missing.')
    }

    if (!(await isSupported())) {
        throw new Error('Firebase messaging is unavailable in this browser.')
    }

    const permission = interactive
        ? await Notification.requestPermission()
        : Notification.permission

    if (permission !== 'granted') {
        throw new Error(
            'Notification permission was not granted.',
        )
    }

    const registration = await registerServiceWorker()

    const messaging = getMessaging(firebaseApp)

    const token = await getToken(messaging, {
        vapidKey,
        serviceWorkerRegistration: registration,
    })

    if (!token) {
        throw new Error('Unable to generate an FCM token.')
    }

    return token
}

// Receive messages while the application is open.
export async function listenForMessages() {
    if (!firebaseApp || !(await isSupported())) {
        return () => {}
    }

    const messaging = getMessaging(firebaseApp)

    return onMessage(messaging, async (payload) => {
        if (Notification.permission !== 'granted') {
            return
        }

        const registration = await navigator.serviceWorker.ready

        await registration.showNotification(
            payload.notification?.title ?? 'New notification',
            {
                body: payload.notification?.body ?? '',
                tag: payload.messageId,
                data: { appLink: payload.data?.linkUrl },
            },
        )
    })
}

// Invalidate the browser's subscription, independently of Firebase Auth sign-out.
export async function revokeFcmToken(): Promise<void> {
    if (localAuthMode) {
        localStorage.removeItem('push-local-mock-token')
        return
    }
    if (!firebaseApp || !(await isSupported())) throw new Error('Browser messaging is unavailable.')
    const deleted = await deleteToken(getMessaging(firebaseApp))
    if (!deleted) throw new Error("Browser push subscription could not be revoked.")
    const registration = await navigator.serviceWorker.getRegistration()
    if (registration) {
        const displayed = await registration.getNotifications()
        displayed.forEach(notification => notification.close())
    }
}
