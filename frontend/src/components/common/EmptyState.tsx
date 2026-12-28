import { Stack, Text, ThemeIcon } from '@mantine/core'
import { Inbox } from 'lucide-react'

interface EmptyStateProps {
    title: string
    description: string
}

export default function EmptyState({
                                       title,
                                       description,
                                   }: EmptyStateProps) {
    return (
        <Stack align="center" gap="xs" py="xl">
            <ThemeIcon
                size={48}
                radius="xl"
                color="gray"
                variant="light"
            >
                <Inbox size={24} />
            </ThemeIcon>

            <Text fw={600}>{title}</Text>

            <Text size="sm" c="dimmed" ta="center">
                {description}
            </Text>
        </Stack>
    )
}