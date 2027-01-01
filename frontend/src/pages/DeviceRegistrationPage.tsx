import {
    Alert,
    Button,
    Card,
    Group,
    Stack,
    Text,
    Title,
} from '@mantine/core'

import {
    AlertCircle,
    Bell,
    CheckCircle,
} from 'lucide-react'

import { localAuthMode } from '../config/firebase'
import { useRegisterDevice } from '../hooks/useRegisterDevice'
import { getErrorMessage } from '../utils/getErrorMessage'
import axios from 'axios'

export default function DeviceRegistrationPage() {
    const registration = useRegisterDevice()

    const error = registration.error

    const errorMessage = axios.isAxiosError(error)
        ? getErrorMessage(error)
        : error?.message

    return (
        <Stack gap="xl">
            <div>
                <Title order={1}>Devices</Title>

                <Text c="dimmed" size="sm" mt="xs">
                    Manage browser push notification registration.
                </Text>
            </div>

            <Card withBorder padding="xl" radius="md" maw={600}>
                <Stack gap="lg">
                    <Group>
                        <Bell size={24} />

                        <Title order={3}>
                            Browser notifications
                        </Title>
                    </Group>

                    <Text c="dimmed" size="sm">
                        {localAuthMode ? "Register a simulated device. No real push messages are delivered in local mock mode." : "Register this browser to receive push notifications."}
                    </Text>

                    <Button
                        leftSection={<Bell size={18} />}
                        loading={registration.isPending}
                        onClick={() => registration.mutate()}
                    >
                        {localAuthMode ? "Register or refresh mock device" : "Enable or refresh push notifications"}
                    </Button>

                    {registration.isSuccess && (
                        <Alert
                            color="teal"
                            icon={<CheckCircle size={18} />}
                            title="Browser registered successfully"
                        >
                            Device ID: {registration.data.id}
                            <br />
                            Platform: {registration.data.platform}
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
                </Stack>
            </Card>
        </Stack>
    )
}