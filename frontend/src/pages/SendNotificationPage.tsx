import { useState } from 'react'
import type { FormEvent } from 'react'

import {
    Alert,
    Button,
    Card,
    Pagination,
    PasswordInput,
    SegmentedControl,
    Select,
    SimpleGrid,
    Stack,
    Text,
    Textarea,
    TextInput,
    Title,
} from '@mantine/core'

import { AlertCircle, Send } from 'lucide-react'

import { useTemplates } from '../hooks/useTemplates'
import { useSendNotification } from '../hooks/useSendNotification'

import type {
    TemplateRequest,
    TemplateVariables,
} from '../types/template'

import type {
    TestNotificationRequest,
} from '../types/notification'

import {
    extractVariables,
    renderTemplate,
    isValidLink,
    hasInvalidPlaceholder,
} from '../utils/templateUtils'

import { getErrorMessage } from '../utils/getErrorMessage'

import TemplatePreview from '../components/templates/TemplatePreview'
import DeliveryResult from '../components/notifications/DeliveryResult'

export default function SendNotificationPage() {
    const [recipientType, setRecipientType] = useState('user')
    const [messageType, setMessageType] = useState('template')

    const [userId, setUserId] = useState('')
    const [token, setToken] = useState('')

    const [templateId, setTemplateId] =
        useState<string | null>(null)

    const [templatePage, setTemplatePage] = useState(1)

    const [title, setTitle] = useState('')
    const [body, setBody] = useState('')
    const [linkUrl, setLinkUrl] = useState('')

    const [variables, setVariables] =
        useState<TemplateVariables>({})

    const [validationError, setValidationError] = useState('')

    const [notificationId, setNotificationId] =
        useState<number | null>(null)

    const templates = useTemplates(templatePage - 1, 50)
    const sendNotification = useSendNotification()

    const selectedTemplate = templates.data?.content.find(
        (item) => String(item.id) === templateId,
    )

    // Reuse the template preview for custom messages.
    const preview: TemplateRequest =
        messageType === 'template'
            ? {
                name: selectedTemplate?.name ?? '',
                title: selectedTemplate?.title ?? '',
                body: selectedTemplate?.body ?? '',
                linkUrl: selectedTemplate?.linkUrl ?? null,
            }
            : {
                name: 'custom',
                title,
                body,
                linkUrl: linkUrl.trim() || null,
            }

    const variableNames = extractVariables(preview)

    const templateOptions =
        templates.data?.content.map((item) => ({
            value: String(item.id),
            label: item.name,
        })) ?? []

    // Validate recipient, content and rendered message lengths.
    const validate = (): string | null => {
        if (recipientType === 'user') {
            if (
                !/^[1-9]\d*$/.test(userId.trim()) ||
                !Number.isSafeInteger(Number(userId))
            ) {
                return 'Enter a valid positive user ID.'
            }
        }

        if (recipientType === 'token') {
            if (!/^[!-~]{1,2048}$/.test(token.trim())) {
                return 'Enter a valid device token.'
            }
        }

        if (messageType === 'template' && !selectedTemplate) {
            return 'Select a notification template.'
        }

        if (messageType === 'custom') {
            if (!title.trim() || !body.trim()) {
                return 'Title and body are required.'
            }
        }

        if (
            hasInvalidPlaceholder(preview.title) ||
            hasInvalidPlaceholder(preview.body) ||
            hasInvalidPlaceholder(preview.linkUrl ?? '')
        ) {
            return 'The message contains invalid placeholders.'
        }

        if (variableNames.length > 50) {
            return 'A maximum of 50 variables is supported.'
        }

        for (const name of variableNames) {
            if (name.length > 100) {
                return 'Variable names cannot exceed 100 characters.'
            }

            if (
                !Object.hasOwn(variables, name) ||
                !variables[name].trim()
            ) {
                return `Enter a value for ${name}.`
            }
        }

        const renderedTitle = renderTemplate(
            preview.title,
            variables,
        )

        const renderedBody = renderTemplate(
            preview.body,
            variables,
        )

        const renderedLink = renderTemplate(
            preview.linkUrl ?? '',
            variables,
        )

        if (Array.from(renderedTitle).length > 65) {
            return 'Notification title exceeds 65 characters.'
        }

        if (Array.from(renderedBody).length > 240) {
            return 'Notification body exceeds 240 characters.'
        }

        if (
            renderedLink.length > 2048 ||
            !isValidLink(renderedLink)
        ) {
            return 'Enter a valid HTTPS notification link.'
        }

        return null
    }

    const handleSubmit = async (
        event: FormEvent<HTMLFormElement>,
    ) => {
        event.preventDefault()

        if (sendNotification.isPending) {
            return
        }

        setValidationError('')
        sendNotification.reset()

        const error = validate()

        if (error) {
            setValidationError(error)
            return
        }

        // Include only variables used by the current message.
        const activeVariables = Object.fromEntries(
            variableNames.map((name) => [
                name,
                variables[name],
            ]),
        )

        const request: TestNotificationRequest = {
            ...(recipientType === 'user'
                ? { userId: Number(userId) }
                : { token: token.trim() }),

            ...(messageType === 'template'
                ? { template: selectedTemplate!.name }
                : {
                    title: title.trim(),
                    body: body.trim(),
                    ...(linkUrl.trim()
                        ? { linkUrl: linkUrl.trim() }
                        : {}),
                }),

            variables: activeVariables,
        }

        setNotificationId(null)

        try {
            const result =
                await sendNotification.mutateAsync(request)

            setNotificationId(result.id)

            // Clear the direct device token after submission.
            setToken('')
        } catch {
            // Display the backend error in the form.
        }
    }

    return (
        <Stack gap="xl">
            <div>
                <Title order={1}>Send notification</Title>

                <Text size="sm" c="dimmed" mt={6}>
                    Send a test notification to a user or device.
                </Text>
            </div>

            <SimpleGrid cols={{ base: 1, md: 2 }} spacing="xl">
                <Card withBorder padding="lg" radius="md">
                    <form onSubmit={handleSubmit}>
                        <Stack gap="lg">
                            <Title order={3}>Recipient</Title>

                            <SegmentedControl
                                fullWidth
                                value={recipientType}
                                onChange={setRecipientType}
                                data={[
                                    { label: 'User ID', value: 'user' },
                                    { label: 'Device token', value: 'token' },
                                ]}
                            />

                            {recipientType === 'user' ? (
                                <TextInput
                                    label="User ID"
                                    placeholder="Enter user ID"
                                    description="Send to registered devices of this user."
                                    inputMode="numeric"
                                    value={userId}
                                    onChange={(event) =>
                                        setUserId(event.currentTarget.value)
                                    }
                                    required
                                />
                            ) : (
                                <PasswordInput
                                    label="FCM device token"
                                    description="Send directly to a registered device."
                                    placeholder="Enter device token"
                                    autoComplete="off"
                                    maxLength={2048}
                                    value={token}
                                    onChange={(event) =>
                                        setToken(event.currentTarget.value)
                                    }
                                    required
                                />
                            )}

                            <Title order={3}>Message</Title>

                            <SegmentedControl
                                fullWidth
                                value={messageType}
                                onChange={(value) => {
                                    setMessageType(value)
                                    setVariables({})
                                    setValidationError('')
                                }}
                                data={[
                                    { label: 'Template', value: 'template' },
                                    { label: 'Custom', value: 'custom' },
                                ]}
                            />

                            {messageType === 'template' ? (
                                <>
                                    <Select
                                        label="Select template"
                                        placeholder={
                                            templates.isPending
                                                ? 'Loading templates...'
                                                : 'Choose a template'
                                        }
                                        data={templateOptions}
                                        value={templateId}
                                        disabled={templates.isPending}
                                        searchable
                                        clearable
                                        nothingFoundMessage="No matching templates"
                                        onChange={(value) => {
                                            setTemplateId(value)
                                            setVariables({})
                                        }}
                                    />

                                    {templates.isError && (
                                        <Alert color="red">
                                            {getErrorMessage(templates.error)}

                                            <Button
                                                type="button"
                                                variant="subtle"
                                                onClick={() => void templates.refetch()}
                                            >
                                                Retry
                                            </Button>
                                        </Alert>
                                    )}

                                    {templates.data?.totalElements === 0 && (
                                        <Alert color="blue">
                                            Create a template or use a custom message.
                                        </Alert>
                                    )}

                                    {templates.data &&
                                        templates.data.totalPages > 1 && (
                                            <Pagination
                                                size="sm"
                                                total={templates.data.totalPages}
                                                value={templatePage}
                                                onChange={(value) => {
                                                    setTemplatePage(value)
                                                    setTemplateId(null)
                                                    setVariables({})
                                                }}
                                            />
                                        )}
                                </>
                            ) : (
                                <>
                                    <TextInput
                                        label="Notification title"
                                        placeholder="Enter notification title"
                                        value={title}
                                        maxLength={500}
                                        onChange={(event) =>
                                            setTitle(event.currentTarget.value)
                                        }
                                        required
                                    />

                                    <Textarea
                                        label="Notification body"
                                        placeholder="Enter your notification message"
                                        minRows={4}
                                        autosize
                                        maxLength={10000}
                                        value={body}
                                        onChange={(event) =>
                                            setBody(event.currentTarget.value)
                                        }
                                        required
                                    />

                                    <TextInput
                                        label="Link URL"
                                        placeholder="https://example.com"
                                        description="Optional HTTPS destination"
                                        maxLength={2048}
                                        value={linkUrl}
                                        onChange={(event) =>
                                            setLinkUrl(event.currentTarget.value)
                                        }
                                    />
                                </>
                            )}

                            {variableNames.length > 0 && (
                                <Stack gap="sm">
                                    <Text fw={600}>Message variables</Text>

                                    {variableNames.map((name) => (
                                        <TextInput
                                            key={name}
                                            label={name}
                                            placeholder={`Enter ${name}`}
                                            maxLength={2048}
                                            value={
                                                Object.hasOwn(variables, name)
                                                    ? variables[name]
                                                    : ''
                                            }
                                            onChange={(event) => {
                                                const value = event.currentTarget.value

                                                setVariables((previous) => ({
                                                    ...previous,
                                                    [name]: value,
                                                }))
                                            }}
                                            required
                                        />
                                    ))}
                                </Stack>
                            )}

                            {validationError && (
                                <Alert
                                    color="red"
                                    icon={<AlertCircle size={18} />}
                                >
                                    {validationError}
                                </Alert>
                            )}

                            {sendNotification.isError && (
                                <Alert
                                    color="red"
                                    title="Unable to submit notification"
                                >
                                    {getErrorMessage(sendNotification.error)}
                                </Alert>
                            )}

                            <Button
                                type="submit"
                                size="md"
                                fullWidth
                                leftSection={<Send size={18} />}
                                loading={sendNotification.isPending}
                            >
                                Send notification
                            </Button>
                        </Stack>
                    </form>
                </Card>

                <Stack gap="lg">
                    <Card withBorder padding="lg" radius="md">
                        <TemplatePreview
                            template={preview}
                            variables={variables}
                        />
                    </Card>

                    {notificationId !== null && (
                        <DeliveryResult
                            key={notificationId}
                            notificationId={notificationId}
                        />
                    )}
                </Stack>
            </SimpleGrid>
        </Stack>
    )
}