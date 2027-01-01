import { initializeApp } from 'firebase/app'
import { getAuth } from 'firebase/auth'

export const firebaseConfig = {
    apiKey: import.meta.env.VITE_FIREBASE_API_KEY,
    authDomain: import.meta.env.VITE_FIREBASE_AUTH_DOMAIN,
    projectId: import.meta.env.VITE_FIREBASE_PROJECT_ID,
    storageBucket: import.meta.env.VITE_FIREBASE_STORAGE_BUCKET,
    messagingSenderId:
    import.meta.env.VITE_FIREBASE_MESSAGING_SENDER_ID,
    appId: import.meta.env.VITE_FIREBASE_APP_ID,
}

// Share one Firebase application across authentication and messaging.
export const localAuthMode = import.meta.env.VITE_AUTH_MODE === "local"
export const firebaseApp = localAuthMode ? null : initializeApp(firebaseConfig)

export const auth = firebaseApp ? getAuth(firebaseApp) : null

export const vapidKey =
    import.meta.env.VITE_FIREBASE_VAPID_KEY