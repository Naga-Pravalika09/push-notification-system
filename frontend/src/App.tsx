import { Navigate, Route, Routes } from 'react-router'

import { AuthProvider } from './context/AuthProvider'
import { useAuth } from './hooks/useAuth'
import {
    useForegroundNotifications,
} from './hooks/useForegroundNotifications'

import AppLayout from './layouts/AppLayout'
import DashboardPage from './pages/DashboardPage'
import DeviceRegistrationPage from './pages/DeviceRegistrationPage'

function ApplicationRoutes() {
    const { isAuthenticated } = useAuth()

    useForegroundNotifications()

    if (!isAuthenticated) {
        return (
            <Routes>
                <Route
                    path="/devices"
                    element={<DeviceRegistrationPage />}
                />

                <Route
                    path="*"
                    element={<Navigate to="/devices" replace />}
                />
            </Routes>
        )
    }

    return (
        <Routes>
            <Route element={<AppLayout />}>
                <Route
                    path="/dashboard"
                    element={<DashboardPage />}
                />

                <Route
                    path="/devices"
                    element={<DeviceRegistrationPage />}
                />

                <Route
                    path="*"
                    element={<Navigate to="/dashboard" replace />}
                />
            </Route>
        </Routes>
    )
}

export default function App() {
    return (
        <AuthProvider>
            <ApplicationRoutes />
        </AuthProvider>
    )
}