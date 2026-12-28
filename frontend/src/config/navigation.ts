import {
    LayoutDashboard,
    FileText,
    Send,
    History,
    MonitorSmartphone,
} from 'lucide-react'

import type { LucideIcon } from 'lucide-react'
import type { UserRole } from '../types/user'

interface NavigationItem {
    label: string
    path: string
    icon: LucideIcon
    roles: UserRole[]
}

// Define navigation permissions in one place.
export const navigation: NavigationItem[] = [
    {
        label: 'Dashboard',
        path: '/dashboard',
        icon: LayoutDashboard,
        roles: ['OPS', 'SUPPORT'],
    },
    {
        label: 'Templates',
        path: '/templates',
        icon: FileText,
        roles: ['OPS'],
    },
    {
        label: 'Send notification',
        path: '/send',
        icon: Send,
        roles: ['OPS'],
    },
    {
        label: 'History',
        path: '/history',
        icon: History,
        roles: ['OPS', 'SUPPORT'],
    },
    {
        label: 'Devices',
        path: '/devices',
        icon: MonitorSmartphone,
        roles: ['OPS', 'SUPPORT', 'USER'],
    },
]

export function getAllowedNavigation(role: UserRole) {
    return navigation.filter((item) =>
        item.roles.includes(role),
    )
}