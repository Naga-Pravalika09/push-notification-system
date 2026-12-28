import {
    ActionIcon,
    Table,
    Text,
    Tooltip,
} from '@mantine/core'

import { Eye } from 'lucide-react'

import type {
    NotificationResponse,
} from '../../types/notification'

import { formatDate } from '../../utils/formatDate'

import StatusBadge from '../common/StatusBadge'

interface HistoryTableProps {
    notifications: NotificationResponse[]
    onView: (notification: NotificationResponse) => void
}

export default function HistoryTable({
                                         notifications,
                                         onView,
                                     }: HistoryTableProps) {
    return (
        <Table.ScrollContainer minWidth={950}>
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
                        <Table.Th>Last error</Table.Th>
                        <Table.Th>Details</Table.Th>
                    </Table.Tr>
                </Table.Thead>

                <Table.Tbody>
                    {notifications.map((item) => (
                        <Table.Tr
                            key={item.id}
                            onClick={() => onView(item)}
                            style={{ cursor: 'pointer' }}
                        >
                            <Table.Td>
                                <Text size="sm" fw={500}>
                                    #{item.id}
                                </Text>
                            </Table.Td>

                            <Table.Td>
                                <Text
                                    size="sm"
                                    fw={500}
                                    maw={280}
                                    lineClamp={1}
                                >
                                    {item.renderedTitle}
                                </Text>

                                <Text
                                    size="xs"
                                    c="dimmed"
                                    maw={280}
                                    lineClamp={2}
                                >
                                    {item.renderedBody}
                                </Text>
                            </Table.Td>

                            <Table.Td>
                                <Text size="sm">
                                    {item.userId ?? 'Direct'}
                                </Text>
                            </Table.Td>

                            <Table.Td>
                                <StatusBadge status={item.status} />
                            </Table.Td>

                            <Table.Td>
                                <Text size="sm">
                                    {item.attempts}
                                </Text>
                            </Table.Td>

                            <Table.Td>
                                <Text size="sm">
                                    {formatDate(item.createdAt)}
                                </Text>
                            </Table.Td>

                            <Table.Td>
                                <Text
                                    size="xs"
                                    c={item.lastError ? 'red' : 'dimmed'}
                                    maw={160}
                                    lineClamp={2}
                                >
                                    {item.lastError ?? '—'}
                                </Text>
                            </Table.Td>

                            <Table.Td>
                                <Tooltip label="View notification details">
                                    <ActionIcon
                                        variant="light"
                                        color="teal"
                                        aria-label={`View notification ${item.id}`}
                                        onClick={(event) => {
                                            event.stopPropagation()
                                            onView(item)
                                        }}
                                    >
                                        <Eye size={17} />
                                    </ActionIcon>
                                </Tooltip>
                            </Table.Td>
                        </Table.Tr>
                    ))}
                </Table.Tbody>
            </Table>
        </Table.ScrollContainer>
    )
}