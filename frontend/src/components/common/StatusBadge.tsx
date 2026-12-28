import { Badge } from '@mantine/core'
import type { NotificationStatus } from '../../types/notification'

interface StatusBadgeProps {
    status: NotificationStatus
}

const statusColors: Record<NotificationStatus, string> = {
    SENT: 'teal',
    FAILED: 'red',
    QUEUED: 'yellow',
}

// Keep delivery status colours consistent across screens.
export default function StatusBadge({
                                        status,
                                    }: StatusBadgeProps) {
    return (
        <Badge
            color={statusColors[status]}
            variant="light"
            radius="sm"
        >
            {status}
        </Badge>
    )
}