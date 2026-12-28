import { useEffect, useState } from 'react'
import axios from 'axios'

import {
    Alert,
    Badge,
    Button,
    Card,
    Container,
    Group,
    PasswordInput,
    Stack,
    Text,
    Title,
} from '@mantine/core'

import {
    Bell,
    CheckCircle,
    AlertCircle,
    LogOut,
} from 'lucide-react'

import { useAuth } from '../hooks/useAuth'
import { useRegisterDevice } from '../hooks/useRegisterDevice'
import {
    listenForMessages,
} from '../services/pushNotificationService'

export default function DeviceRegistrationPage() {
    const [token, setToken] = useState('')
    const { login, logout, isAuthenticated } = useAuth()
    const registration = useRegisterDevice()

    // Subscribe to foreground messages and clean up on unmount.
    useEffect(() => {
        let unsubscribe: (() => void) | undefined
        let active = true

        listenForMessages()
            .then((stopListening) => {
                if (active) {
                    unsubscribe = stopListening
                } else {
                    stopListening()
                }
            })
            .catch((error) => {
                console.error('Messaging initialization failed', error)
            })

        return () => {
            active = false
            unsubscribe?.()
        }
    }, [])

    const handleLogin = () => {
        if (!token.trim()) {
            return
        }

        login(token)
        setToken('')
    }

    const handleLogout = () => {
        registration.reset()
        logout()
    }

    const error = registration.error

    const errorMessage = axios.isAxiosError(error)
        ? error.response?.data?.message ?? 'Device registration failed.'
        : error?.message

    return (
        <Container size="sm" py={60}>
            <Stack gap="lg">
                <Group justify="space-between">
                    <Title order={2}>Push Notification System</Title>

                    <Badge color="teal" variant="light">
                        Development
                    </Badge>
                </Group>

                <Card withBorder shadow="xs" padding="xl">
                    <Stack gap="lg">
                        <Group>
                            <Bell size={28} />
                            <Title order={3}>Browser registration</Title>
                        </Group>

                        <Text c="dimmed" size="sm">
                            Enable push notifications to receive updates
                            directly on this browser.
                        </Text>

                        {!isAuthenticated ? (
                            <>
                                <PasswordInput
                                    label="Development access token"
                                    description="Enter your generated JWT"
                                    placeholder="Paste your JWT"
                                    value={token}
                                    onChange={(event) =>
                                        setToken(event.currentTarget.value)
                                    }
                                    required
                                />

                                <Button
                                    onClick={handleLogin}
                                    disabled={!token.trim()}
                                >
                                    Continue
                                </Button>
                            </>
                        ) : (
                            <>
                                <Button
                                    leftSection={<Bell size={18} />}
                                    loading={registration.isPending}
                                    disabled={registration.isSuccess}
                                    onClick={() => registration.mutate()}
                                >
                                    Enable push notifications
                                </Button>

                                {registration.isSuccess && (
                                    <Alert
                                        color="teal"
                                        icon={<CheckCircle size={18} />}
                                        title="Browser registered successfully"
                                    >
                                        <Text size="sm">
                                            Device ID: {registration.data.id}
                                        </Text>

                                        <Text size="sm">
                                            User ID: {registration.data.userId}
                                        </Text>

                                        <Text size="sm">
                                            Platform: {registration.data.platform}
                                        </Text>
                                    </Alert>
                                )}

                                {registration.isError && (
                                    <Alert
                                        color="red"
                                        icon={<AlertCircle size={18} />}
                                        title="Registration failed"
                                    >
                                        {errorMessage}
                                    </Alert>
                                )}

                                <Button
                                    variant="subtle"
                                    color="gray"
                                    leftSection={<LogOut size={16} />}
                                    onClick={handleLogout}
                                    disabled={registration.isPending}
                                >
                                    Clear development session
                                </Button>
                            </>
                        )}
                    </Stack>
                </Card>
            </Stack>
        </Container>
    )
}