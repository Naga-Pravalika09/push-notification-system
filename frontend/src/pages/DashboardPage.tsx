import {
    Button,
    Group,
    Stack,
    Text,
    Title,
} from '@mantine/core'

import { RefreshCw } from 'lucide-react'

import {
    useIsFetching,
    useQueryClient,
} from '@tanstack/react-query'

import DashboardStats from '../components/dashboard/DashboardStats'
import RecentNotifications from '../components/dashboard/RecentNotifications'

export default function DashboardPage() {
    const queryClient = useQueryClient()

    const statsFetching = useIsFetching({
        queryKey: ['dashboard'],
    })

    const notificationsFetching = useIsFetching({
        queryKey: ['notifications'],
    })

    // Refresh statistics and notification history together.
    const refreshDashboard = async () => {
        await Promise.all([
            queryClient.invalidateQueries({
                queryKey: ['dashboard'],
            }),
            queryClient.invalidateQueries({
                queryKey: ['notifications'],
            }),
        ])
    }

    return (
        <Stack gap="xl">
            <Group justify="space-between">
                <div>
                    <Title order={1}>Dashboard</Title>

                    <Text size="sm" c="dimmed" mt={6}>
                        Monitor notification activity and delivery status.
                    </Text>
                </div>

                <Button
                    variant="default"
                    leftSection={<RefreshCw size={16} />}
                    loading={statsFetching + notificationsFetching > 0}
                    onClick={() => void refreshDashboard()}
                >
                    Refresh
                </Button>
            </Group>

            <DashboardStats />

            <RecentNotifications />
        </Stack>
    )
}