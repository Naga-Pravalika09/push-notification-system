import { useState } from 'react'
import type { ReactNode } from 'react'
import { AuthContext } from './AuthContext'
import { setAuthToken } from '../api/apiClient'
import { queryClient } from '../config/queryClient'

interface AuthProviderProps {
    children: ReactNode
}

export function AuthProvider({
                                 children,
                             }: AuthProviderProps) {
    const [isAuthenticated, setIsAuthenticated] = useState(false)

    // Configure the API client for the current session.
    const login = (token: string) => {
        queryClient.clear()
        setAuthToken(token.trim())
        setIsAuthenticated(true)
    }

    // Clear authentication and cached user data.
    const logout = () => {
        setAuthToken(null)
        queryClient.clear()
        setIsAuthenticated(false)
    }

    return (
        <AuthContext.Provider
            value={{ isAuthenticated, login, logout }}
        >
            {children}
        </AuthContext.Provider>
    )
}