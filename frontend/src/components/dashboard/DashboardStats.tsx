import { SimpleGrid, Skeleton } from '@mantine/core'

import {
    CheckCircle,
    CircleX,
    Send,
    TriangleAlert,
} from 'lucide-react'

import { useDashboard } from '../../hooks/useDashboard'
import { getErrorMessage } from '../../utils/getErrorMessage'
import ErrorState from '../common/ErrorState'
import StatCard from './StatCard'

export default function DashboardStats() {
    const { data, isPending, isError, error, refetch } =
        useDashboard()

    if (isPending) {
        return (
            <SimpleGrid cols={{ base: 1, xs: 2, xl: 4 }}>
                {Array.from({ length: 4 }, (_, index) => (
                    <Skeleton key={index} height={145} radius="md" />
                ))}
            </SimpleGrid>
        )
    }

    if (isError) {
        return (
            <ErrorState
                message={getErrorMessage(error)}
                onRetry={() => void refetch()}
            />
        )
    }

    return (
        <SimpleGrid
            cols={{ base: 1, xs: 2, xl: 4 }}
            spacing="md"
        >
            <StatCard
                label="Sent today"
                value={data.sentToday}
                description="Successful notifications"
                icon={Send}
                color="teal"
            />

            <StatCard
                label="Failed today"
                value={data.failedToday}
                description="Unsuccessful notifications"
                icon={CircleX}
                color="red"
            />

            <StatCard
                label="Sent in 7 days"
                value={data.sentLastSevenDays}
                description="Last seven days"
                icon={CheckCircle}
                color="blue"
            />

            <StatCard
                label="Failed in 7 days"
                value={data.failedLastSevenDays}
                description="Last seven days"
                icon={TriangleAlert}
                color="orange"
            />
        </SimpleGrid>
    )
}