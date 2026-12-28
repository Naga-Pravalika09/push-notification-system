import { useState } from 'react'
import { useSearchParams } from 'react-router'

import {
    Button,
    Card,
    Group,
    Pagination,
    Select,
    Skeleton,
    Stack,
    Text,
    Title,
} from '@mantine/core'

import { RefreshCw } from 'lucide-react'

import {
    useNotifications,
} from '../hooks/useNotifications'

import type {
    NotificationResponse,
    NotificationStatus,
} from '../types/notification'

import type {
    NotificationFilters,
} from '../api/notificationApi'

import HistoryFilters from '../components/notifications/HistoryFilters'
import HistoryTable from '../components/notifications/HistoryTable'
import NotificationDetailsDrawer from '../components/notifications/NotificationDetailsDrawer'

import EmptyState from '../components/common/EmptyState'
import ErrorState from '../components/common/ErrorState'

import { getErrorMessage } from '../utils/getErrorMessage'

const allowedStatuses: NotificationStatus[] = [
    'SENT',
    'FAILED',
    'QUEUED',
]

const allowedPageSizes = [5, 10, 20, 50, 100]

export default function NotificationHistoryPage() {
    const [searchParams, setSearchParams] = useSearchParams()

    const [selected, setSelected] =
        useState<NotificationResponse | null>(null)

    const requestedPage = Number(
        searchParams.get('page') ?? 1,
    )

    const requestedSize = Number(
        searchParams.get('size') ?? 10,
    )

    // Protect pagination against invalid URL parameters.
    const page =
        Number.isSafeInteger(requestedPage) &&
        requestedPage > 0 &&
        requestedPage <= 1_000_001
            ? requestedPage
            : 1

    const size = allowedPageSizes.includes(requestedSize)
        ? requestedSize
        : 10

    const userId = searchParams.get('userId')
    const status = searchParams.get('status')

    const from = searchParams.get('from')
    const to = searchParams.get('to')

    // Convert UI pagination to Spring's zero-based pagination.
    const filters: NotificationFilters = {
        page: page - 1,
        size,

        ...(userId &&
            /^[1-9]\d*$/.test(userId) &&
            Number.isSafeInteger(Number(userId)) && {
                userId: Number(userId),
            }),

        ...(status &&
            allowedStatuses.includes(
                status as NotificationStatus,
            ) && {
                status: status as NotificationStatus,
            }),

        ...(from && { from }),
        ...(to && { to }),
    }

    const {
        data,
        isPending,
        isFetching,
        isError,
        error,
        refetch,
    } = useNotifications(filters)

    const handlePageChange = (nextPage: number) => {
        const params = new URLSearchParams(searchParams)

        params.set('page', String(nextPage))
        params.set('size', String(size))

        setSearchParams(params)
    }

    const handlePageSizeChange = (value: string | null) => {
        if (!value) {
            return
        }

        const params = new URLSearchParams(searchParams)

        params.set('size', value)
        params.set('page', '1')

        setSearchParams(params)
    }

    const firstRecord =
        data && data.content.length > 0
            ? (page - 1) * size + 1
            : 0

    const lastRecord =
        data && data.content.length > 0
            ? (page - 1) * size + data.content.length
            : 0

    return (
        <Stack gap="xl">
            <Group justify="space-between">
                <div>
                    <Title order={1}>
                        Notification history
                    </Title>

                    <Text size="sm" c="dimmed" mt={6}>
                        Search notifications and investigate delivery results.
                    </Text>
                </div>

                <Button
                    variant="default"
                    loading={isFetching}
                    leftSection={<RefreshCw size={16} />}
                    onClick={() => void refetch()}
                >
                    Refresh
                </Button>
            </Group>

            <HistoryFilters key={searchParams.toString()} />

            <Card withBorder radius="md" padding="lg">
                <Stack gap="lg">
                    <Group justify="space-between">
                        <Title order={3}>
                            Notifications
                        </Title>

                        {data && (
                            <Text size="sm" c="dimmed">
                                {data.totalElements.toLocaleString('en-IN')}
                                {' '}records
                            </Text>
                        )}
                    </Group>

                    {isPending && (
                        <Stack gap="sm">
                            {Array.from({ length: 6 }, (_, index) => (
                                <Skeleton key={index} height={52} />
                            ))}
                        </Stack>
                    )}

                    {isError && (
                        <ErrorState
                            message={getErrorMessage(error)}
                            onRetry={() => void refetch()}
                        />
                    )}

                    {!isError && data?.content.length === 0 && (
                        <Stack align="center">
                            <EmptyState
                                title="No notifications found"
                                description="Try another filter or clear your search."
                            />

                            <Button
                                variant="light"
                                onClick={() => setSearchParams({})}
                            >
                                Reset filters
                            </Button>
                        </Stack>
                    )}

                    {!isError && data && data.content.length > 0 && (
                        <>
                            <HistoryTable
                                notifications={data.content}
                                onView={setSelected}
                            />

                            <Group justify="space-between">
                                <Group gap="sm">
                                    <Text size="sm" c="dimmed">
                                        Showing {firstRecord}–{lastRecord} of{' '}
                                        {data.totalElements.toLocaleString('en-IN')}
                                    </Text>

                                    <Select
                                        aria-label="Rows per page"
                                        w={85}
                                        size="xs"
                                        allowDeselect={false}
                                        value={String(size)}
                                        data={allowedPageSizes.map(String)}
                                        onChange={handlePageSizeChange}
                                    />
                                </Group>

                                {data.totalPages > 1 && (
                                    <Pagination
                                        total={data.totalPages}
                                        value={page}
                                        onChange={handlePageChange}
                                        siblings={1}
                                        boundaries={1}
                                        size="sm"
                                    />
                                )}
                            </Group>
                        </>
                    )}
                </Stack>
            </Card>

            <NotificationDetailsDrawer
                notification={selected}
                onClose={() => setSelected(null)}
            />
        </Stack>
    )
}