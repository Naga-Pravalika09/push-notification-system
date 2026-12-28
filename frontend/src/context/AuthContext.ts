import { createContext } from 'react'

export interface AuthContextValue {
    isAuthenticated: boolean
    login: (token: string) => void
    logout: () => void
}

// Share authentication state across components.
export const AuthContext =
    createContext<AuthContextValue | null>(null)