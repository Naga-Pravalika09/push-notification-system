import { useState } from 'react'
import type { FormEvent } from 'react'

import {
    Alert,
    Button,
    Group,
    SimpleGrid,
    Stack,
    Text,
    Textarea,
    TextInput,
} from '@mantine/core'

import { notifications } from '@mantine/notifications'
import { AlertCircle, Save } from 'lucide-react'

import type {
    TemplateRequest,
    TemplateResponse,
    TemplateVariables,
} from '../../types/template'

import {
    extractVariables,
    hasInvalidPlaceholder,
    isValidLink,
} from '../../utils/templateUtils'

import { useSaveTemplate } from '../../hooks/useTemplates'
import { getErrorMessage } from '../../utils/getErrorMessage'

import TemplatePreview from './TemplatePreview'

interface TemplateEditorProps {
    template?: TemplateResponse
    onClose: () => void
}

type FormErrors = Partial<
    Record<keyof TemplateRequest, string>
>

export default function TemplateEditor({
                                           template,
                                           onClose,
                                       }: TemplateEditorProps) {
    const [form, setForm] = useState<TemplateRequest>({
        name: template?.name ?? '',
        title: template?.title ?? '',
        body: template?.body ?? '',
        linkUrl: template?.linkUrl ?? '',
    })

    const [variables, setVariables] =
        useState<TemplateVariables>({})

    const [errors, setErrors] = useState<FormErrors>({})

    const saveTemplate = useSaveTemplate()

    const variableNames = extractVariables(form)

    // Update a field and remove its previous validation error.
    const updateField = (
        field: keyof TemplateRequest,
        value: string,
    ) => {
        setForm((previous) => ({
            ...previous,
            [field]: value,
        }))

        setErrors((previous) => ({
            ...previous,
            [field]: undefined,
        }))
    }

    // Validate the template before calling the backend.
    const validate = (): boolean => {
        const nextErrors: FormErrors = {}

        if (!form.name.trim()) {
            nextErrors.name = 'Template name is required.'
        } else if (!/^[a-zA-Z0-9_-]+$/.test(form.name)) {
            nextErrors.name =
                'Use letters, numbers, hyphens or underscores.'
        }

        if (!form.title.trim()) {
            nextErrors.title = 'Title is required.'
        } else if (hasInvalidPlaceholder(form.title)) {
            nextErrors.title = 'Invalid placeholder syntax.'
        }

        if (!form.body.trim()) {
            nextErrors.body = 'Body is required.'
        } else if (hasInvalidPlaceholder(form.body)) {
            nextErrors.body = 'Invalid placeholder syntax.'
        }

        if (form.linkUrl) {
            if (hasInvalidPlaceholder(form.linkUrl)) {
                nextErrors.linkUrl = 'Invalid placeholder syntax.'
            } else if (!isValidLink(form.linkUrl)) {
                nextErrors.linkUrl = 'Enter a valid HTTPS URL.'
            }
        }

        setErrors(nextErrors)

        return Object.keys(nextErrors).length === 0
    }

    const handleSubmit = async (
        event: FormEvent<HTMLFormElement>,
    ) => {
        event.preventDefault()

        if (!validate()) {
            return
        }

        const request: TemplateRequest = {
            name: form.name.trim(),
            title: form.title.trim(),
            body: form.body.trim(),
            linkUrl: form.linkUrl?.trim() || null,
        }

        try {
            await saveTemplate.mutateAsync({
                id: template?.id,
                request,
            })

            notifications.show({
                color: 'teal',
                title: template
                    ? 'Template updated'
                    : 'Template created',
                message: `${request.name} saved successfully.`,
            })

            onClose()
        } catch {
            // The mutation error is displayed below the form.
        }
    }

    return (
        <form onSubmit={handleSubmit}>
            <SimpleGrid cols={{ base: 1, md: 2 }} spacing="xl">
                <Stack gap="md">
                    <TextInput
                        label="Template name"
                        placeholder="order-shipped"
                        description="Unique identifier used when sending"
                        value={form.name}
                        maxLength={100}
                        error={errors.name}
                        onChange={(event) =>
                            updateField('name', event.currentTarget.value)
                        }
                        required
                    />

                    <TextInput
                        label="Notification title"
                        placeholder="Your order has shipped"
                        value={form.title}
                        maxLength={500}
                        error={errors.title}
                        onChange={(event) =>
                            updateField('title', event.currentTarget.value)
                        }
                        required
                    />

                    <Textarea
                        label="Notification body"
                        placeholder="Order {{orderId}} arrives on {{eta}}."
                        description="Use double curly braces for variables."
                        value={form.body}
                        minRows={4}
                        autosize
                        maxLength={10000}
                        error={errors.body}
                        onChange={(event) =>
                            updateField('body', event.currentTarget.value)
                        }
                        required
                    />

                    <TextInput
                        label="Link URL"
                        placeholder="https://example.com/orders/{{orderId}}"
                        description="Optional HTTPS destination"
                        value={form.linkUrl ?? ''}
                        maxLength={2048}
                        error={errors.linkUrl}
                        onChange={(event) =>
                            updateField('linkUrl', event.currentTarget.value)
                        }
                    />

                    {variableNames.length > 0 && (
                        <Stack gap="sm">
                            <Text fw={600}>Sample variables</Text>

                            <Text size="xs" c="dimmed">
                                These values are used only for the preview.
                            </Text>

                            {variableNames.map((name) => (
                                <TextInput
                                    key={name}
                                    label={name}
                                    placeholder={`Enter sample ${name}`}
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
                                />
                            ))}
                        </Stack>
                    )}

                    {saveTemplate.isError && (
                        <Alert
                            color="red"
                            icon={<AlertCircle size={18} />}
                        >
                            {getErrorMessage(saveTemplate.error)}
                        </Alert>
                    )}

                    <Group justify="flex-end">
                        <Button
                            variant="default"
                            type="button"
                            onClick={onClose}
                            disabled={saveTemplate.isPending}
                        >
                            Cancel
                        </Button>

                        <Button
                            type="submit"
                            leftSection={<Save size={16} />}
                            loading={saveTemplate.isPending}
                        >
                            {template ? 'Save changes' : 'Create template'}
                        </Button>
                    </Group>
                </Stack>

                <TemplatePreview
                    template={form}
                    variables={variables}
                />
            </SimpleGrid>
        </form>
    )
}