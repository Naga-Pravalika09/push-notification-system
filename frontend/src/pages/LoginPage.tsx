import { useState } from 'react'
import type { FormEvent } from 'react'

import {
    Alert,
    Button,
    Card,
    Group,
    PasswordInput,
    Stack,
    Text,
    TextInput,
    ThemeIcon,
    Title,
} from '@mantine/core'

import {
    AlertCircle,
    BellRing,
    Lock,
    Mail,
} from 'lucide-react'

import { FirebaseError } from 'firebase/app'

import { localAuthMode } from '../config/firebase'
import { useAuth } from '../hooks/useAuth'

import styles from './LoginPage.module.css'

export default function LoginPage() {
    const { login } = useAuth()

    const [email, setEmail] = useState('')
    const [password, setPassword] = useState('')
    const [error, setError] = useState('')
    const [submitting, setSubmitting] = useState(false)

    // Authenticate the user through Firebase.
    const handleSubmit = async (
        event: FormEvent<HTMLFormElement>,
    ) => {
        event.preventDefault()

        if ((!localAuthMode && !email.trim()) || !password) {
            setError(localAuthMode ? 'Enter a development JWT.' : 'Enter your email and password.')
            return
        }

        setError('')
        setSubmitting(true)

        try {
            await login(email, password)
        } catch (err) {
            if (err instanceof FirebaseError) {
                switch (err.code) {
                    case 'auth/invalid-credential':
                    case 'auth/user-not-found':
                    case 'auth/wrong-password':
                        setError('Invalid email or password.')
                        break

                    case 'auth/too-many-requests':
                        setError('Too many attempts. Please try again later.')
                        break

                    case 'auth/network-request-failed':
                        setError('Check your internet connection.')
                        break

                    default:
                        setError('Unable to sign in. Please try again.')
                }
            } else {
                setError(localAuthMode ? 'Invalid or expired development token, or API unavailable.' : 'An unexpected error occurred.')
            }
        } finally {
            setSubmitting(false)
        }
    }

    return (
        <main className={styles.page}>
            <div className={styles.container}>
                <Stack gap="xl">
                    <Group justify="center" gap="sm">
                        <ThemeIcon size={44} radius="md">
                            <BellRing size={24} />
                        </ThemeIcon>

                        <Text size="xl" className={styles.brand}>
                            Push Notifications
                        </Text>
                    </Group>

                    <Card
                        withBorder
                        radius="lg"
                        className={styles.card}
                    >
                        <form onSubmit={handleSubmit}>
                            <Stack gap="lg">
                                <div>
                                    <Title order={2}>Welcome back</Title>

                                    <Text size="sm" c="dimmed" mt="xs">
                                        {localAuthMode ? "Local mock mode — no real notifications are sent." : "Sign in to manage your notifications."}
                                    </Text>
                                </div>

                                {error && (
                                    <Alert
                                        color="red"
                                        icon={<AlertCircle size={18} />}
                                    >
                                        {error}
                                    </Alert>
                                )}

                                {!localAuthMode && <TextInput
                                    label="Email address"
                                    placeholder="Enter your email"
                                    type="email"
                                    autoComplete="email"
                                    leftSection={<Mail size={17} />}
                                    value={email}
                                    onChange={(event) =>
                                        setEmail(event.currentTarget.value)
                                    }
                                    required
                                />}

                                <PasswordInput
                                    label={localAuthMode ? "Development JWT" : "Password"}
                                    placeholder={localAuthMode ? "Paste a local development token" : "Enter your password"}
                                    autoComplete="current-password"
                                    leftSection={<Lock size={17} />}
                                    value={password}
                                    onChange={(event) =>
                                        setPassword(event.currentTarget.value)
                                    }
                                    required
                                />

                                <Button
                                    type="submit"
                                    fullWidth
                                    size="md"
                                    loading={submitting}
                                >
                                    Sign in
                                </Button>
                            </Stack>
                        </form>
                    </Card>

                    <Text size="xs" c="dimmed" ta="center">
                        Notification Operations Console
                    </Text>
                </Stack>
            </div>
        </main>
    )
}