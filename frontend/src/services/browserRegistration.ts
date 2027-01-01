import axios from 'axios'
import type { SessionUser } from '../config/authSession'
import { localAuthMode } from '../config/firebase'
import { getSessionUser } from '../config/authSession'
import { registerDevice, removeDevice, removeDeviceByToken } from '../api/deviceApi'
import { generateFcmToken, revokeFcmToken } from './pushNotificationService'

const key = localAuthMode ? 'push-mock-registration-v1' : 'push-browser-registration-v1'
type Registration = { uid: string; ids: number[] }
function read(): Registration | null {
    try {
        const value: unknown = JSON.parse(localStorage.getItem(key) ?? 'null')
        if (!value || typeof value !== 'object') return null
        const record = value as Registration
        return typeof record.uid === 'string' && Array.isArray(record.ids)
            && record.ids.every(id => Number.isSafeInteger(id) && id > 0) ? record : null
    } catch { return null }
}
function write(record: Registration | null) {
    if (record) localStorage.setItem(key, JSON.stringify(record))
    else localStorage.removeItem(key)
}

// Serialize registration and logout within a tab and, where available, across tabs.
let queue: Promise<unknown> = Promise.resolve()
function serialize<T>(fn: () => Promise<T>): Promise<T> {
    const run = () => navigator.locks ? navigator.locks.request(key, fn) : fn()
    const result = queue.then(run, run)
    queue = result.catch(() => undefined)
    return result
}

async function removeId(id: number, bearer: string) {
    try { await removeDevice(id, bearer) }
    catch (error) {
        if (!axios.isAxiosError(error) || error.response?.status !== 404) throw error
    }
}

export function reconcileBrowserRegistration(user: SessionUser, interactive = false) {
    return serialize(async () => {
        if (getSessionUser()?.uid !== user.uid) throw new Error('Account changed. Try again.')
        if (!interactive && (localAuthMode ? !read() : (!('Notification' in window) || Notification.permission !== 'granted'))) return null
        let existing = read()
        if (existing && existing.uid !== user.uid) {
            // Never transfer a token owned by another user. Invalidate the old subscription first.
            await revokeFcmToken()
            write(null)
            existing = null
        }
        const bearer = await user.getIdToken()
        let token = await generateFcmToken(interactive)
        if (getSessionUser()?.uid !== user.uid) throw new Error('Account changed. Try again.')
        const result = await registerDevice({ token, platform: 'WEB' }, bearer).catch(async error => {
            if (!axios.isAxiosError(error) || error.response?.status !== 409) throw error
            // Legacy registration on a shared browser: rotate rather than taking over its token.
            await revokeFcmToken()
            token = await generateFcmToken(false)
            if (getSessionUser()?.uid !== user.uid) throw new Error('Account changed. Try again.')
            return registerDevice({ token, platform: 'WEB' }, bearer)
        })
        if (getSessionUser()?.uid !== user.uid) {
            await removeId(result.id, bearer)
            throw new Error('Account changed. Try again.')
        }
        const ids = [...new Set([result.id, ...(existing?.ids ?? [])])]
        write({ uid: user.uid, ids })
        for (const id of ids) if (id !== result.id) await removeId(id, bearer)
        write({ uid: user.uid, ids: [result.id] })
        return result
    })
}

export function unregisterBrowser(user: SessionUser) {
    return serialize(async () => {
        const existing = read()
        // A previously switched account must not remove the current account's subscription.
        if (existing && existing.uid !== user.uid) return
        let serverRemoved = false
        try {
            const bearer = await user.getIdToken()
            for (const id of existing?.ids ?? []) await removeId(id, bearer)
            if (localAuthMode || ('Notification' in window && Notification.permission === 'granted')) {
                try {
                    const token = await generateFcmToken(false)
                    await removeDeviceByToken(token, bearer)
                } catch (error) {
                    if (!existing?.ids.length) throw error
                }
            }
            serverRemoved = true
        } catch {
            // If the server is offline, successful provider invalidation also prevents future delivery.
        }
        if (localAuthMode && !serverRemoved) throw new Error("Unable to remove mock registration. Try again.")
        try {
            await revokeFcmToken()
        } catch {
            if (!serverRemoved) throw new Error('Could not disable browser notifications. Check your connection and retry sign out.')
        }
        write(null)
    })
}
