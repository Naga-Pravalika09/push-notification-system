import { auth, localAuthMode } from './firebase'

export interface SessionUser {
    uid: string
    getIdToken: () => Promise<string>
}
const storageKey = 'push-local-session'
let localUser: SessionUser | null = null
export function getSessionUser(): SessionUser | null {
    return localAuthMode ? localUser : auth?.currentUser ?? null
}
export function restoreLocalToken(): string | null {
    return localAuthMode ? sessionStorage.getItem(storageKey) : null
}
export function setLocalSession(id: number, token: string) {
    if (!localAuthMode) throw new Error('Local authentication is disabled.')
    localUser = { uid: String(id), getIdToken: async () => token }
    sessionStorage.setItem(storageKey, token)
    return localUser
}
export function clearLocalSession() {
    localUser = null
    sessionStorage.removeItem(storageKey)
}
