import { useContext } from 'react'
import { AuthContext } from '../context/AuthContext'

// Access authentication state from React components.
export function useAuth() {
    const context = useContext(AuthContext)

    if (!context) {
        throw new Error(
            'useAuth must be used inside AuthProvider',
        )
    }

    return context
}