import {
    Card,
    Divider,
    Drawer,
    Group,
    Stack,
    Text,
    Title,
} from '@mantine/core'

import {
    Bell,
    Link as LinkIcon,
    User,
} from 'lucide-react'

import type {
    NotificationResponse,
} from '../../types/notification'

import DeliveryResult from './DeliveryResult'
import { formatDate } from '../../utils/formatDate'

interface NotificationDetailsDrawerProps {
    notification: NotificationResponse | null
    onClose: () => void
}

export default function NotificationDetailsDrawer({
                                                      notification,
                                                      onClose,
                                                  }: NotificationDetailsDrawerProps) {
    return (
        <Drawer
            opened={notification !== null}
            onClose={onClose}
            position="right"
            size="lg"
            title="Notification details"
            padding="lg"
        >
            {notification && (
                <Stack gap="lg">
                    <Card withBorder padding="lg" radius="md">
                        <Stack gap="md">
                            <Group>
                                <Bell size={20} />

                                <Title order={3}>
                                    Notification #{notification.id}
                                </Title>
                            </Group>

                            <Divider />

                            <Group gap="xs">
                                <User size={16} />

                                <Text size="sm">
                                    {notification.userId !== null
                                        ? `User ID: ${notification.userId}`
                                        : 'Direct device token'}
                                </Text>
                            </Group>

                            <Text size="sm">
                                Template ID:{' '}
                                {notification.templateId ?? 'Custom message'}
                            </Text>

                            <Text size="sm">
                                Created: {formatDate(notification.createdAt)}
                            </Text>
                        </Stack>
                    </Card>

                    <Card withBorder padding="lg" radius="md">
                        <Stack gap="sm">
                            <Text fw={600}>Rendered notification</Text>

                            <Text size="xs" c="dimmed">
                                TITLE
                            </Text>

                            <Text
                                fw={500}
                                style={{ overflowWrap: 'anywhere' }}
                            >
                                {notification.renderedTitle}
                            </Text>

                            <Text size="xs" c="dimmed">
                                BODY
                            </Text>

                            <Text
                                size="sm"
                                style={{
                                    whiteSpace: 'pre-wrap',
                                    overflowWrap: 'anywhere',
                                }}
                            >
                                {notification.renderedBody}
                            </Text>

                            {notification.renderedLink && (
                                <>
                                    <Group gap="xs">
                                        <LinkIcon size={15} />

                                        <Text size="xs" c="dimmed">
                                            LINK
                                        </Text>
                                    </Group>

                                    <Text
                                        size="sm"
                                        c="teal"
                                        style={{ overflowWrap: 'anywhere' }}
                                    >
                                        {notification.renderedLink}
                                    </Text>
                                </>
                            )}
                        </Stack>
                    </Card>

                    <DeliveryResult
                        key={notification.id}
                        notificationId={notification.id}
                    />
                </Stack>
            )}
        </Drawer>
    )
}