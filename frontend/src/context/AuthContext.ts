import { createContext } from 'react'
import type { User } from 'firebase/auth'

export interface AuthContextValue {
    user: User | null
    isAuthenticated: boolean
    loading: boolean
    login: (email: string, password: string) => Promise<void>
    logout: () => Promise<void>
}

// Share the current Firebase session across the application.
export const AuthContext =
    createContext<AuthContextValue | null>(null)