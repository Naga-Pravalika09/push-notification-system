import {
    AppShell,
    Badge,
    Burger,
    Button,
    Divider,
    Group,
    NavLink,
    Stack,
    Text,
    ThemeIcon,
} from '@mantine/core'

import { useDisclosure } from '@mantine/hooks'

import {
    BellRing,
    LayoutDashboard,
    MonitorSmartphone,
    LogOut,
    FileText,
    Send,
    History,
} from 'lucide-react'

import {
    Link,
    Outlet,
    useLocation,
    useNavigate,
} from 'react-router'

import { useAuth } from '../hooks/useAuth'

import styles from './AppLayout.module.css'

const navigation = [
    {
        label: 'Dashboard',
        path: '/dashboard',
        icon: LayoutDashboard,
    },
    {
        label: 'Templates',
        path: '/templates',
        icon: FileText,
    },
    {
        label: 'Send notification',
        path: '/send',
        icon: Send,
    },
    {
        label: 'History',
        path: '/history',
        icon: History,
    },
    {
        label: 'Devices',
        path: '/devices',
        icon: MonitorSmartphone,
    },
]

export default function AppLayout() {
    const [opened, { toggle, close }] = useDisclosure(false)

    const location = useLocation()
    const navigate = useNavigate()
    const { logout } = useAuth()

    const handleLogout = async () => {
        await logout()
        close()
        navigate('/login', { replace: true })
    }

    return (
        <AppShell
            header={{ height: 64 }}
            navbar={{
                width: 240,
                breakpoint: 'sm',
                collapsed: { mobile: !opened },
            }}
            padding={0}
        >
            <AppShell.Header className={styles.header}>
                <Group
                    h="100%"
                    px="md"
                    justify="space-between"
                    wrap="nowrap"
                >
                    <Group gap="sm" wrap="nowrap">
                        <Burger
                            opened={opened}
                            onClick={toggle}
                            hiddenFrom="sm"
                            size="sm"
                            aria-label="Toggle navigation"
                        />

                        <ThemeIcon size={36} radius="md">
                            <BellRing size={21} />
                        </ThemeIcon>

                        <Text size="lg" className={styles.brand}>
                            Push Notifications
                        </Text>
                    </Group>

                    <Badge
                        variant="light"
                        color="teal"
                        visibleFrom="sm"
                    >
                        Operations console
                    </Badge>
                </Group>
            </AppShell.Header>

            <AppShell.Navbar className={styles.sidebar}>
                <Stack h="100%">
                    <Text
                        size="xs"
                        fw={600}
                        c="dimmed"
                        tt="uppercase"
                        px="sm"
                    >
                        Workspace
                    </Text>

                    <div className={styles.navigation}>
                        {navigation.map((item) => (
                            <NavLink
                                key={item.path}
                                component={Link}
                                to={item.path}
                                label={item.label}
                                leftSection={<item.icon size={19} />}
                                active={location.pathname === item.path}
                                className={styles.navItem}
                                onClick={close}
                            />
                        ))}
                    </div>

                    <Divider />

                    <Button
                        variant="subtle"
                        color="gray"
                        justify="flex-start"
                        leftSection={<LogOut size={18} />}
                        onClick={handleLogout}
                    >
                        Sign out
                    </Button>
                </Stack>
            </AppShell.Navbar>

            <AppShell.Main className={styles.main}>
                <div className={styles.content}>
                    <Outlet />
                </div>
            </AppShell.Main>
        </AppShell>
    )
}