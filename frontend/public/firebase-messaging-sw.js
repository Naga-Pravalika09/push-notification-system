/* global importScripts, firebase, self */

// Register before Firebase installs its own click handler. Handle only our foreground notifications.
self.addEventListener('notificationclick', event => {
    const link = event.notification.data?.appLink
    if (!link) return
    event.stopImmediatePropagation()
    event.notification.close()
    event.waitUntil((async () => {
        try {
            const url = new URL(link)
            if (url.protocol !== 'https:' || url.username || url.password) return
            await self.clients.openWindow(url.href)
        } catch { /* Ignore invalid links. */ }
    })())
})

importScripts(
    'https://www.gstatic.com/firebasejs/11.10.0/firebase-app-compat.js',
)

importScripts(
    'https://www.gstatic.com/firebasejs/11.10.0/firebase-messaging-compat.js',
)

// Read the public Firebase configuration during registration.
const params = new URL(self.location.href).searchParams

firebase.initializeApp({
    apiKey: params.get('apiKey'),
    projectId: params.get('projectId'),
    messagingSenderId: params.get('messagingSenderId'),
    appId: params.get('appId'),
})

// Firebase displays notification payloads in the background.
firebase.messaging()