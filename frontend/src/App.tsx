import {
    Alert,
    Button,
    Center,
    Loader,
    Stack,
} from '@mantine/core'

import {
    Navigate,
    Route,
    Routes,
} from 'react-router'

import { useBrowserRegistration } from './hooks/useBrowserRegistration'
import { AuthProvider } from './context/AuthProvider'
import { useAuth } from './hooks/useAuth'
import { useCurrentUser } from './hooks/useCurrentUser'

import {
    useForegroundNotifications,
} from './hooks/useForegroundNotifications'

import {
    getAllowedNavigation,
} from './config/navigation'

import { getErrorMessage } from './utils/getErrorMessage'

import AppLayout from './layouts/AppLayout'
import LoginPage from './pages/LoginPage'
import DashboardPage from './pages/DashboardPage'
import DeviceRegistrationPage from './pages/DeviceRegistrationPage'
import TemplatesPage from './pages/TemplatesPage'
import SendNotificationPage from './pages/SendNotificationPage'
import NotificationHistoryPage from './pages/NotificationHistoryPage'

import type {
    CurrentUserResponse,
} from './types/user'

interface ProtectedRoutesProps {
    profile: CurrentUserResponse
}

function ProtectedRoutes({
                             profile,
                         }: ProtectedRoutesProps) {
    useForegroundNotifications()
    useBrowserRegistration()

    const allowedRoutes = getAllowedNavigation(profile.role)

    const homePage =
        profile.role === 'USER' ? '/devices' : '/dashboard'

    const pages: Record<string, React.ReactNode> = {
        '/dashboard': <DashboardPage />,
        '/templates': <TemplatesPage />,
        '/send': <SendNotificationPage />,
        '/history': <NotificationHistoryPage />,
        '/devices': <DeviceRegistrationPage />,
    }

    return (
        <Routes>
            <Route element={<AppLayout profile={profile} />}>
                {allowedRoutes.map((item) => (
                    <Route
                        key={item.path}
                        path={item.path}
                        element={pages[item.path]}
                    />
                ))}

                <Route
                    path="*"
                    element={<Navigate to={homePage} replace />}
                />
            </Route>
        </Routes>
    )
}

function AuthenticatedApplication() {
    const { logout } = useAuth()

    const {
        data: profile,
        isPending,
        isError,
        error,
        refetch,
    } = useCurrentUser()

    if (isPending) {
        return (
            <Center h="100vh">
                <Loader color="teal" />
            </Center>
        )
    }

    // Require a valid backend profile before showing the console.
    if (isError || !profile) {
        return (
            <Center h="100vh" p="md">
                <Stack maw={450}>
                    <Alert
                        color="red"
                        title="Unable to load your account"
                    >
                        {getErrorMessage(error)}
                    </Alert>

                    <Button onClick={() => void refetch()}>
                        Try again
                    </Button>

                    <Button
                        variant="default"
                        onClick={() => void logout().catch(() => undefined)}
                    >
                        Sign out
                    </Button>
                </Stack>
            </Center>
        )
    }

    return <ProtectedRoutes profile={profile} />
}

function ApplicationRoutes() {
    const { isAuthenticated, loading } = useAuth()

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
                <Route
                    path="/login"
                    element={<LoginPage />}
                />

                <Route
                    path="*"
                    element={<Navigate to="/login" replace />}
                />
            </Routes>
        )
    }

    return <AuthenticatedApplication />
}

export default function App() {
    return (
        <AuthProvider>
            <ApplicationRoutes />
        </AuthProvider>
    )
}