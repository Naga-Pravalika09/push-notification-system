import { Center, Loader } from '@mantine/core'
import { Navigate, Route, Routes } from 'react-router'
import SendNotificationPage from './pages/SendNotificationPage'
import { AuthProvider } from './context/AuthProvider'
import { useAuth } from './hooks/useAuth'
import TemplatesPage from './pages/TemplatesPage'
import NotificationHistoryPage from './pages/NotificationHistoryPage'
import {
    useForegroundNotifications,
} from './hooks/useForegroundNotifications'

import AppLayout from './layouts/AppLayout'
import LoginPage from './pages/LoginPage'
import DashboardPage from './pages/DashboardPage'
import DeviceRegistrationPage from './pages/DeviceRegistrationPage'

function AuthenticatedRoutes() {
    useForegroundNotifications()

    return (
        <Routes>
            <Route element={<AppLayout />}>
                <Route
                    path="/dashboard"
                    element={<DashboardPage />}
                />
                <Route
                    path="/templates"
                    element={<TemplatesPage />}
                />

                <Route
                    path="/send"
                    element={<SendNotificationPage />}
                />

                <Route
                    path="/history"
                    element={<NotificationHistoryPage />}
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

function ApplicationRoutes() {
    const { isAuthenticated, loading } = useAuth()

    // Wait until Firebase restores the existing session.
    if (loading) {
        return (
            <Center h="100vh">
                <Loader color="teal" />
            </Center>
        )
    }

    if (!isAuthenticated) {
        return (
            <Routes>
                <Route path="/login" element={<LoginPage />} />

                <Route
                    path="*"
                    element={<Navigate to="/login" replace />}
                />
            </Routes>
        )
    }

    return <AuthenticatedRoutes />
}

export default function App() {
    return (
        <AuthProvider>
            <ApplicationRoutes />
        </AuthProvider>
    )
}