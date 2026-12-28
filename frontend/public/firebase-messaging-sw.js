/* global importScripts, firebase, self */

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