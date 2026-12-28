import {
  Badge,
  Button,
  Card,
  Container,
  Group,
  Stack,
  Text,
  Title,
} from '@mantine/core'
import { notifications } from '@mantine/notifications'
import { Bell, CheckCircle } from 'lucide-react'

function App() {
  // Verify that in-app notifications are configured.
  const showNotification = () => {
    notifications.show({
      title: 'Frontend ready',
      message: 'Mantine notification service is working.',
      color: 'teal',
      icon: <CheckCircle size={18} />,
    })
  }

  return (
      <Container size="sm" py={80}>
        <Card withBorder shadow="xs" padding="xl" radius="md">
          <Stack gap="lg">
            <Group justify="space-between">
              <Bell size={32} color="var(--mantine-color-teal-7)" />

              <Badge color="teal" variant="light">
                Development
              </Badge>
            </Group>

            <div>
              <Title order={2}>
                Push Notification System
              </Title>

              <Text c="dimmed" mt="xs">
                Manage templates, send notifications and
                monitor delivery status.
              </Text>
            </div>

            <Button
                leftSection={<Bell size={18} />}
                onClick={showNotification}
            >
              Test UI Notification
            </Button>
          </Stack>
        </Card>
      </Container>
  )
}

export default App