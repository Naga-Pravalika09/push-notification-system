import { useEffect, useState } from 'react'
import type { ReactNode } from 'react'

import {
    onAuthStateChanged,
    signInWithEmailAndPassword,
    signOut,
} from 'firebase/auth'

import type { SessionUser } from '../config/authSession'
import { clearLocalSession, getSessionUser, restoreLocalToken, setLocalSession } from '../config/authSession'
import { apiClient } from '../api/apiClient'
import type { CurrentUserResponse } from '../types/user'

import { auth } from '../config/firebase'
import { queryClient } from '../config/queryClient'
import { notifications } from '@mantine/notifications'
import { unregisterBrowser } from '../services/browserRegistration'
import { AuthContext } from './AuthContext'

interface AuthProviderProps {
    children: ReactNode
}

export function AuthProvider({
                                 children,
                             }: AuthProviderProps) {
    const [user, setUser] = useState<SessionUser | null>(null)
    const [loading, setLoading] = useState(() => Boolean(auth || restoreLocalToken()))

    // Restore the Firebase session after a page refresh.
    useEffect(() => {
        if (!auth) {
            const token = restoreLocalToken()
            let active = true
            if (!token) return
            void apiClient.get<CurrentUserResponse>('/me', {
                headers: { Authorization: `Bearer ${token}` },
            }).then(({ data }) => {
                if (active) setUser(setLocalSession(data.id, token))
            }).catch(() => {
                if (active) clearLocalSession()
            }).finally(() => { if (active) setLoading(false) })
            return () => { active = false }
        }
        const unsubscribe = onAuthStateChanged(
            auth,
            (currentUser) => {
                queryClient.clear()
                setUser(currentUser)
                setLoading(false)
            },
        )

        return unsubscribe
    }, [])

    const login = async (email: string, password: string) => {
        if (!auth) {
            const token = password.trim()
            const { data } = await apiClient.get<CurrentUserResponse>('/me', {
                headers: { Authorization: `Bearer ${token}` },
            })
            queryClient.clear()
            setUser(setLocalSession(data.id, token))
            return
        }
        await signInWithEmailAndPassword(
            auth,
            email.trim(),
            password,
        )
    }

    const logout = async () => {
        try {
            if (!auth) {
                const current = getSessionUser()
                if (current) await unregisterBrowser(current)
                clearLocalSession()
                setUser(null)
                queryClient.clear()
                return
            }
            const current = auth.currentUser
            if (current) await unregisterBrowser(current)
            await signOut(auth)
            queryClient.clear()
        } catch (error) {
            notifications.show({ color: 'red', title: 'Sign out failed',
                message: error instanceof Error ? error.message : 'Try again.' })
            throw error
        }
    }

    return (
        <AuthContext.Provider
            value={{
                user,
                isAuthenticated: Boolean(user),
                loading,
                login,
                logout,
            }}
        >
            {children}
        </AuthContext.Provider>
    )
}