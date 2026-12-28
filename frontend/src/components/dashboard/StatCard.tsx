import {
    Card,
    Group,
    Stack,
    Text,
    ThemeIcon,
} from '@mantine/core'

import type { LucideIcon } from 'lucide-react'

interface StatCardProps {
    label: string
    value: number
    description: string
    icon: LucideIcon
    color: string
}

export default function StatCard({
                                     label,
                                     value,
                                     description,
                                     icon: Icon,
                                     color,
                                 }: StatCardProps) {
    return (
        <Card withBorder padding="lg" radius="md">
            <Group justify="space-between" wrap="nowrap">
                <Stack gap={6}>
                    <Text size="sm" c="dimmed" fw={500}>
                        {label}
                    </Text>

                    <Text size="2rem" fw={700} lh={1.2}>
                        {value.toLocaleString('en-IN')}
                    </Text>

                    <Text size="xs" c="dimmed">
                        {description}
                    </Text>
                </Stack>

                <ThemeIcon
                    size={46}
                    radius="md"
                    color={color}
                    variant="light"
                >
                    <Icon size={24} />
                </ThemeIcon>
            </Group>
        </Card>
    )
}