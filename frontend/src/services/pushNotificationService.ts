import {
    getMessaging,
    getToken,
    isSupported,
    onMessage,
} from 'firebase/messaging'

import {
    firebaseApp,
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
export async function generateFcmToken(): Promise<string> {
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

    const permission = await Notification.requestPermission()

    if (permission !== 'granted') {
        throw new Error(
            'Notification permission was not granted.',
        )
    }

    if (!(await isSupported())) {
        throw new Error(
            'Firebase messaging is unavailable in this browser.',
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
    if (!(await isSupported())) {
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
            },
        )
    })
}