import {
    Group,
    Stack,
    Text,
    ThemeIcon,
} from '@mantine/core'

import { BellRing } from 'lucide-react'

import type {
    TemplateRequest,
    TemplateVariables,
} from '../../types/template'

import { renderTemplate } from '../../utils/templateUtils'

import styles from './TemplatePreview.module.css'

interface TemplatePreviewProps {
    template: TemplateRequest
    variables: TemplateVariables
}

export default function TemplatePreview({
                                            template,
                                            variables,
                                        }: TemplatePreviewProps) {
    const title = renderTemplate(template.title, variables)
    const body = renderTemplate(template.body, variables)

    const link = renderTemplate(
        template.linkUrl ?? '',
        variables,
    )

    const titleLength = Array.from(title).length
    const bodyLength = Array.from(body).length

    return (
        <Stack gap="md">
            <Text fw={600}>Live notification preview</Text>

            <div className={styles.wrapper}>
                <div className={styles.phone}>
                    <div className={styles.camera} />

                    <div className={styles.time}>09:41</div>

                    <div className={styles.notification}>
                        <Group justify="space-between" mb="sm">
                            <Group gap={6}>
                                <ThemeIcon size={24} radius="sm">
                                    <BellRing size={14} />
                                </ThemeIcon>

                                <Text size="xs" fw={600} c="dark">
                                    Push Notifications
                                </Text>
                            </Group>

                            <Text size="xs" c="dimmed">
                                now
                            </Text>
                        </Group>

                        <Text fw={600} size="sm" c="dark">
                            {title || 'Notification title'}
                        </Text>

                        <Text
                            size="sm"
                            c="dark"
                            mt={4}
                            className={styles.message}
                        >
                            {body || 'Your notification message appears here.'}
                        </Text>

                        {link && (
                            <Text
                                size="xs"
                                mt="sm"
                                className={styles.link}
                            >
                                {link}
                            </Text>
                        )}
                    </div>
                </div>
            </div>

            <Group justify="space-between">
                <Text
                    size="xs"
                    c={titleLength > 65 ? 'red' : 'dimmed'}
                >
                    Title: {titleLength}/65
                </Text>

                <Text
                    size="xs"
                    c={bodyLength > 240 ? 'red' : 'dimmed'}
                >
                    Body: {bodyLength}/240
                </Text>
            </Group>

            {(titleLength > 65 || bodyLength > 240) && (
                <Text size="xs" c="red">
                    The rendered sample exceeds the delivery limits.
                </Text>
            )}

            <Text size="xs" c="dimmed">
                Preview uses sample data. Actual appearance depends on
                the receiving device.
            </Text>
        </Stack>
    )
}