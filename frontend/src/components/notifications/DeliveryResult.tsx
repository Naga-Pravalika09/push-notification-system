import { useEffect, useState } from 'react'
import { localAuthMode } from '../../config/firebase'
import { useQueryClient } from '@tanstack/react-query'

import {
    Alert,
    Button,
    Card,
    Divider,
    Group,
    Loader,
    Stack,
    Text,
    Title,
} from '@mantine/core'

import { RefreshCw } from 'lucide-react'

import { useNotificationDetails } from '../../hooks/useNotificationDetails'
import { getErrorMessage } from '../../utils/getErrorMessage'
import { formatDate } from '../../utils/formatDate'
import StatusBadge from '../common/StatusBadge'

interface DeliveryResultProps {
    notificationId: number
}

export default function DeliveryResult({
                                           notificationId,
                                       }: DeliveryResultProps) {
    const queryClient = useQueryClient()

    const [trackingUntil] = useState(
        () => Date.now() + 120_000,
    )

    const [timedOut, setTimedOut] = useState(false)

    const {
        data,
        isPending,
        isError,
        error,
        refetch,
        isFetching,
    } = useNotificationDetails(
        notificationId,
        trackingUntil,
    )

    // Stop automatic tracking after two minutes.
    useEffect(() => {
        const timer = window.setTimeout(() => {
            setTimedOut(true)
        }, Math.max(0, trackingUntil - Date.now()))

        return () => window.clearTimeout(timer)
    }, [trackingUntil])

    // Refresh related screens when delivery finishes.
    useEffect(() => {
        if (data?.status === 'SENT' || data?.status === 'FAILED') {
            void queryClient.invalidateQueries({
                queryKey: ['dashboard'],
            })

            void queryClient.invalidateQueries({
                queryKey: ['notifications'],
            })
        }
    }, [data?.status, queryClient])

    return (
        <Card withBorder padding="lg" radius="md">
            <Stack gap="md">
                <Group justify="space-between">
                    <Title order={3}>Delivery result</Title>

                    <Button
                        variant="default"
                        size="xs"
                        loading={isFetching}
                        leftSection={<RefreshCw size={14} />}
                        onClick={() => void refetch()}
                    >
                        Refresh
                    </Button>
                </Group>

                <Text size="sm">
                    Notification ID: #{notificationId}
                </Text>

                {isPending && (
                    <Group>
                        <Loader size="sm" />

                        <Text size="sm">Checking delivery status...</Text>
                    </Group>
                )}

                {isError && (
                    <Alert color="red">
                        {getErrorMessage(error)}
                    </Alert>
                )}

                {data && (
                    <>
                        <Group>
                            <Text size="sm" fw={500}>
                                Status
                            </Text>

                            <StatusBadge status={data.status} />
                        </Group>

                        {data.status === 'QUEUED' && !timedOut && (
                            <Alert color="blue">
                                The background worker is processing your notification.
                            </Alert>
                        )}

                        {data.status === 'QUEUED' && timedOut && (
                            <Alert color="yellow">
                                Automatic tracking has ended. Refresh to check
                                the latest delivery status.
                            </Alert>
                        )}

                        {data.status === 'SENT' && (
                            <Alert color="teal">
                                {localAuthMode ? "Mock provider accepted the notification." : "Firebase accepted the notification."}
                            </Alert>
                        )}

                        {data.status === 'FAILED' && (
                            <Alert color="red">
                                {data.lastError ?? 'Delivery failed.'}
                            </Alert>
                        )}

                        <Text size="sm">
                            Attempts: {data.attempts}
                        </Text>

                        <Text size="sm">
                            Created: {formatDate(data.createdAt)}
                        </Text>

                        {data.sentAt && (
                            <Text size="sm">
                                Sent: {formatDate(data.sentAt)}
                            </Text>
                        )}

                        <Divider />

                        <Text fw={600} size="sm">
                            Device delivery details
                        </Text>

                        {data.deliveries.length === 0 && (
                            <Text size="sm" c="dimmed">
                                No device delivery records available.
                            </Text>
                        )}

                        {data.deliveries.map((delivery, index) => (
                            <Card
                                key={`${delivery.deviceId ?? 'direct'}-${index}`}
                                withBorder
                                padding="sm"
                            >
                                <Stack gap="xs">
                                    <Group justify="space-between">
                                        <Text size="sm" fw={500}>
                                            {delivery.deviceId
                                                ? `Device #${delivery.deviceId}`
                                                : 'Direct or removed device'}
                                        </Text>

                                        <StatusBadge status={delivery.status} />
                                    </Group>

                                    <Text size="xs">
                                        Attempts: {delivery.attempts}
                                    </Text>

                                    {delivery.fcmMessageId && (
                                        <Text
                                            size="xs"
                                            c="dimmed"
                                            style={{ overflowWrap: 'anywhere' }}
                                        >
                                            Firebase ID: {delivery.fcmMessageId}
                                        </Text>
                                    )}

                                    {delivery.lastError && (
                                        <Text size="xs" c="red">
                                            {delivery.lastError}
                                        </Text>
                                    )}
                                </Stack>
                            </Card>
                        ))}
                    </>
                )}
            </Stack>
        </Card>
    )
}