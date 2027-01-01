import {
    AppShell,
    Avatar,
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
    LogOut,
} from 'lucide-react'

import {
    Link,
    Outlet,
    useLocation,
    useNavigate,
} from 'react-router'

import { useAuth } from '../hooks/useAuth'

import {
    getAllowedNavigation,
} from '../config/navigation'

import type {
    CurrentUserResponse,
} from '../types/user'

import styles from './AppLayout.module.css'

interface AppLayoutProps {
    profile: CurrentUserResponse
}

export default function AppLayout({
                                      profile,
                                  }: AppLayoutProps) {
    const [opened, { toggle, close }] = useDisclosure(false)

    const location = useLocation()
    const navigate = useNavigate()

    const { logout } = useAuth()

    const navigation = getAllowedNavigation(profile.role)

    // Generate initials for the profile avatar.
    const initials = profile.name
        .trim()
        .split(/\s+/)
        .slice(0, 2)
        .map((part) => part.charAt(0))
        .join('')
        .toUpperCase()

    const handleLogout = async () => {
        try {
            await logout()
            close()
            navigate('/login', { replace: true })
        } catch { /* AuthProvider displays the failure. */ }
    }

    return (
        <AppShell
            header={{ height: 68 }}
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

                    <Group gap="sm" wrap="nowrap">
                        <Stack gap={2} visibleFrom="sm">
                            <Text size="sm" fw={600}>
                                {profile.name}
                            </Text>

                            <Badge
                                size="sm"
                                color="teal"
                                variant="light"
                            >
                                {profile.role}
                            </Badge>
                        </Stack>

                        <Avatar
                            radius="xl"
                            color="teal"
                            aria-label={profile.name}
                        >
                            {initials}
                        </Avatar>
                    </Group>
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

                    <Stack gap={4} px="sm">
                        <Text size="sm" fw={600}>
                            {profile.name}
                        </Text>

                        <Text size="xs" c="dimmed" truncate>
                            {profile.email}
                        </Text>

                        <Text size="xs" c="dimmed">
                            User ID: {profile.id}
                        </Text>
                    </Stack>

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