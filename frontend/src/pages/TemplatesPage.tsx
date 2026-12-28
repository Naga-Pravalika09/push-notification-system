import { useState } from 'react'

import {
    ActionIcon,
    Alert,
    Button,
    Card,
    Group,
    Modal,
    Pagination,
    Skeleton,
    Stack,
    Table,
    Text,
    Title,
    Tooltip,
} from '@mantine/core'

import { notifications } from '@mantine/notifications'

import {
    Pencil,
    Plus,
    Trash2,
} from 'lucide-react'

import {
    useTemplates,
    useDeleteTemplate,
} from '../hooks/useTemplates'

import type { TemplateResponse } from '../types/template'

import { formatDate } from '../utils/formatDate'
import { getErrorMessage } from '../utils/getErrorMessage'

import TemplateEditor from '../components/templates/TemplateEditor'
import EmptyState from '../components/common/EmptyState'
import ErrorState from '../components/common/ErrorState'

export default function TemplatesPage() {
    const [page, setPage] = useState(1)
    const [editorOpened, setEditorOpened] = useState(false)

    const [selected, setSelected] =
        useState<TemplateResponse | undefined>()

    const [deleting, setDeleting] =
        useState<TemplateResponse | null>(null)

    const { data, isPending, isError, error, refetch } =
        useTemplates(page - 1, 10)

    const deleteMutation = useDeleteTemplate()

    const openCreate = () => {
        setSelected(undefined)
        setEditorOpened(true)
    }

    const openEdit = (template: TemplateResponse) => {
        setSelected(template)
        setEditorOpened(true)
    }

    const closeEditor = () => {
        setEditorOpened(false)
        setSelected(undefined)
    }

    // Return to the previous page when its last row is deleted.
    const handleDelete = async () => {
        if (!deleting) {
            return
        }

        try {
            await deleteMutation.mutateAsync(deleting.id)

            if (data?.content.length === 1 && page > 1) {
                setPage((previous) => previous - 1)
            }

            notifications.show({
                title: 'Template deleted',
                message: `${deleting.name} was removed.`,
                color: 'teal',
            })

            setDeleting(null)
        } catch {
            // Keep the confirmation dialog open on failure.
        }
    }

    return (
        <Stack gap="xl">
            <Group justify="space-between">
                <div>
                    <Title order={1}>Templates</Title>

                    <Text size="sm" c="dimmed" mt={6}>
                        Create and manage reusable notification messages.
                    </Text>
                </div>

                <Button
                    leftSection={<Plus size={18} />}
                    onClick={openCreate}
                >
                    New template
                </Button>
            </Group>

            <Card withBorder radius="md" padding="lg">
                <Stack gap="lg">
                    <Group justify="space-between">
                        <Title order={3}>Notification templates</Title>

                        {data && (
                            <Text size="sm" c="dimmed">
                                {data.totalElements} templates
                            </Text>
                        )}
                    </Group>

                    {isPending && (
                        <Stack gap="sm">
                            {Array.from({ length: 5 }, (_, index) => (
                                <Skeleton key={index} height={48} />
                            ))}
                        </Stack>
                    )}

                    {isError && (
                        <ErrorState
                            message={getErrorMessage(error)}
                            onRetry={() => void refetch()}
                        />
                    )}

                    {!isError && data?.content.length === 0 && (
                        <EmptyState
                            title="No templates yet"
                            description="Create your first notification template."
                        />
                    )}

                    {!isError && data && data.content.length > 0 && (
                        <Table.ScrollContainer minWidth={750}>
                            <Table
                                verticalSpacing="md"
                                horizontalSpacing="sm"
                                highlightOnHover
                            >
                                <Table.Thead>
                                    <Table.Tr>
                                        <Table.Th>Template name</Table.Th>
                                        <Table.Th>Message</Table.Th>
                                        <Table.Th>Last updated</Table.Th>
                                        <Table.Th>Actions</Table.Th>
                                    </Table.Tr>
                                </Table.Thead>

                                <Table.Tbody>
                                    {data.content.map((template) => (
                                        <Table.Tr key={template.id}>
                                            <Table.Td>
                                                <Text fw={600} size="sm">
                                                    {template.name}
                                                </Text>
                                            </Table.Td>

                                            <Table.Td>
                                                <Text size="sm" fw={500} maw={320}>
                                                    {template.title}
                                                </Text>

                                                <Text
                                                    size="xs"
                                                    c="dimmed"
                                                    lineClamp={2}
                                                    maw={320}
                                                >
                                                    {template.body}
                                                </Text>
                                            </Table.Td>

                                            <Table.Td>
                                                <Text size="sm">
                                                    {formatDate(template.updatedAt)}
                                                </Text>
                                            </Table.Td>

                                            <Table.Td>
                                                <Group gap="xs" wrap="nowrap">
                                                    <Tooltip label="Edit template">
                                                        <ActionIcon
                                                            variant="light"
                                                            color="teal"
                                                            aria-label={`Edit ${template.name}`}
                                                            onClick={() => openEdit(template)}
                                                        >
                                                            <Pencil size={16} />
                                                        </ActionIcon>
                                                    </Tooltip>

                                                    <Tooltip label="Delete template">
                                                        <ActionIcon
                                                            variant="light"
                                                            color="red"
                                                            aria-label={`Delete ${template.name}`}
                                                            onClick={() => {
                                                                deleteMutation.reset()
                                                                setDeleting(template)
                                                            }}
                                                        >
                                                            <Trash2 size={16} />
                                                        </ActionIcon>
                                                    </Tooltip>
                                                </Group>
                                            </Table.Td>
                                        </Table.Tr>
                                    ))}
                                </Table.Tbody>
                            </Table>
                        </Table.ScrollContainer>
                    )}

                    {data && data.totalPages > 1 && (
                        <Group justify="flex-end">
                            <Pagination
                                total={data.totalPages}
                                value={page}
                                onChange={setPage}
                            />
                        </Group>
                    )}
                </Stack>
            </Card>

            <Modal
                opened={editorOpened}
                onClose={closeEditor}
                title={selected ? 'Edit template' : 'Create template'}
                size="60rem"
                centered
            >
                {editorOpened && (
                    <TemplateEditor
                        key={selected?.id ?? 'new'}
                        template={selected}
                        onClose={closeEditor}
                    />
                )}
            </Modal>

            <Modal
                opened={deleting !== null}
                onClose={() => setDeleting(null)}
                title="Delete template"
                centered
            >
                <Stack gap="lg">
                    <Text size="sm">
                        Are you sure you want to delete{' '}
                        <strong>{deleting?.name}</strong>?
                    </Text>

                    {deleteMutation.isError && (
                        <Alert color="red">
                            {getErrorMessage(deleteMutation.error)}
                        </Alert>
                    )}

                    <Group justify="flex-end">
                        <Button
                            variant="default"
                            onClick={() => setDeleting(null)}
                            disabled={deleteMutation.isPending}
                        >
                            Cancel
                        </Button>

                        <Button
                            color="red"
                            loading={deleteMutation.isPending}
                            onClick={() => void handleDelete()}
                        >
                            Delete
                        </Button>
                    </Group>
                </Stack>
            </Modal>
        </Stack>
    )
}