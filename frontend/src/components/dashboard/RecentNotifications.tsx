import {
    Button,
    Card, Group,
    Skeleton,
    Stack,
    Table,
    Text,
    Title,
} from '@mantine/core'

import { Link } from 'react-router'
import { ArrowRight } from 'lucide-react'
import { useNotifications } from '../../hooks/useNotifications'
import { formatDate } from '../../utils/formatDate'
import { getErrorMessage } from '../../utils/getErrorMessage'

import StatusBadge from '../common/StatusBadge'
import EmptyState from '../common/EmptyState'
import ErrorState from '../common/ErrorState'

export default function RecentNotifications() {
    const { data, isPending, isError, error, refetch } =
        useNotifications({ page: 0, size: 5 }, 15_000)

    return (
        <Card withBorder padding="lg" radius="md">
            <Stack gap="lg">
                <Group justify="space-between">
                    <div>
                        <Title order={3}>Recent notifications</Title>

                        <Text size="sm" c="dimmed" mt={4}>
                            Latest notification requests and delivery status.
                        </Text>
                    </div>

                    <Button
                        component={Link}
                        to="/history"
                        variant="subtle"
                        rightSection={<ArrowRight size={16} />}
                    >
                        View all
                    </Button>
                </Group>

                {isPending && (
                    <Stack gap="sm">
                        {Array.from({ length: 5 }, (_, index) => (
                            <Skeleton key={index} height={44} />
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
                    <EmptyState
                        title="No notifications yet"
                        description="Sent notifications will appear here."
                    />
                )}

                {!isError && data && data.content.length > 0 && (
                    <Table.ScrollContainer minWidth={720}>
                        <Table
                            verticalSpacing="md"
                            horizontalSpacing="sm"
                            highlightOnHover
                        >
                            <Table.Thead>
                                <Table.Tr>
                                    <Table.Th>ID</Table.Th>
                                    <Table.Th>Notification</Table.Th>
                                    <Table.Th>User ID</Table.Th>
                                    <Table.Th>Status</Table.Th>
                                    <Table.Th>Attempts</Table.Th>
                                    <Table.Th>Created</Table.Th>
                                </Table.Tr>
                            </Table.Thead>

                            <Table.Tbody>
                                {data.content.map((item) => (
                                    <Table.Tr key={item.id}>
                                        <Table.Td>#{item.id}</Table.Td>

                                        <Table.Td>
                                            <Text size="sm" fw={500}>
                                                {item.renderedTitle}
                                            </Text>

                                            <Text
                                                size="xs"
                                                c="dimmed"
                                                lineClamp={1}
                                                maw={240}
                                            >
                                                {item.renderedBody}
                                            </Text>
                                        </Table.Td>

                                        <Table.Td>
                                            {item.userId ?? 'Direct token'}
                                        </Table.Td>

                                        <Table.Td>
                                            <StatusBadge status={item.status} />
                                        </Table.Td>

                                        <Table.Td>{item.attempts}</Table.Td>

                                        <Table.Td>
                                            <Text size="sm">
                                                {formatDate(item.createdAt)}
                                            </Text>
                                        </Table.Td>
                                    </Table.Tr>
                                ))}
                            </Table.Tbody>
                        </Table>
                    </Table.ScrollContainer>
                )}
            </Stack>
        </Card>
    )
}