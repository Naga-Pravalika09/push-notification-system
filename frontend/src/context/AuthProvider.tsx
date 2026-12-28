import { useEffect, useState } from 'react'
import type { ReactNode } from 'react'

import {
    onAuthStateChanged,
    signInWithEmailAndPassword,
    signOut,
} from 'firebase/auth'

import type { User } from 'firebase/auth'

import { auth } from '../config/firebase'
import { queryClient } from '../config/queryClient'
import { AuthContext } from './AuthContext'

interface AuthProviderProps {
    children: ReactNode
}

export function AuthProvider({
                                 children,
                             }: AuthProviderProps) {
    const [user, setUser] = useState<User | null>(null)
    const [loading, setLoading] = useState(true)

    // Restore the Firebase session after a page refresh.
    useEffect(() => {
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
        await signInWithEmailAndPassword(
            auth,
            email.trim(),
            password,
        )
    }

    const logout = async () => {
        await signOut(auth)
        queryClient.clear()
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