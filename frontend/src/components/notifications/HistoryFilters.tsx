import { useState } from 'react'
import type { FormEvent } from 'react'

import {
    Alert,
    Button,
    Card,
    Group,
    Select,
    SimpleGrid,
    Stack,
    TextInput,
} from '@mantine/core'

import {
    AlertCircle,
    RotateCcw,
    Search,
} from 'lucide-react'

import { useSearchParams } from 'react-router'

export default function HistoryFilters() {
    const [searchParams, setSearchParams] = useSearchParams()

    const [userId, setUserId] = useState(
        searchParams.get('userId') ?? '',
    )

    const [status, setStatus] = useState<string | null>(
        searchParams.get('status'),
    )

    const [from, setFrom] = useState(
        searchParams.get('from') ?? '',
    )

    const [to, setTo] = useState(
        searchParams.get('to') ?? '',
    )

    const [error, setError] = useState('')

    // Apply filters together and return to the first page.
    const handleSubmit = (event: FormEvent<HTMLFormElement>) => {
        event.preventDefault()

        setError('')

        if (
            userId.trim() &&
            (!/^[1-9]\d*$/.test(userId.trim()) ||
                !Number.isSafeInteger(Number(userId)))
        ) {
            setError('Enter a valid positive user ID.')
            return
        }

        if (from && to && from > to) {
            setError('Start date cannot be after the end date.')
            return
        }

        const params = new URLSearchParams()

        if (userId.trim()) {
            params.set('userId', userId.trim())
        }

        if (status) {
            params.set('status', status)
        }

        if (from) {
            params.set('from', from)
        }

        if (to) {
            params.set('to', to)
        }

        params.set('page', '1')
        params.set('size', searchParams.get('size') ?? '10')

        setSearchParams(params)
    }

    const clearFilters = () => {
        setUserId('')
        setStatus(null)
        setFrom('')
        setTo('')
        setError('')
        setSearchParams({})
    }

    return (
        <Card withBorder radius="md" padding="lg">
            <form onSubmit={handleSubmit}>
                <Stack gap="md">
                    <SimpleGrid cols={{ base: 1, sm: 2, lg: 4 }}>
                        <TextInput
                            label="User ID"
                            placeholder="Enter user ID"
                            inputMode="numeric"
                            value={userId}
                            onChange={(event) =>
                                setUserId(event.currentTarget.value)
                            }
                        />

                        <Select
                            label="Status"
                            placeholder="All statuses"
                            value={status}
                            clearable
                            onChange={setStatus}
                            data={[
                                { value: 'SENT', label: 'Sent' },
                                { value: 'FAILED', label: 'Failed' },
                                { value: 'QUEUED', label: 'Queued' },
                            ]}
                        />

                        <TextInput
                            label="From date (UTC)"
                            type="date"
                            min="1970-01-01"
                            max="2038-12-31"
                            value={from}
                            onChange={(event) =>
                                setFrom(event.currentTarget.value)
                            }
                        />

                        <TextInput
                            label="To date (UTC)"
                            type="date"
                            min="1970-01-01"
                            max="2038-12-31"
                            value={to}
                            onChange={(event) =>
                                setTo(event.currentTarget.value)
                            }
                        />
                    </SimpleGrid>

                    {error && (
                        <Alert
                            color="red"
                            icon={<AlertCircle size={18} />}
                        >
                            {error}
                        </Alert>
                    )}

                    <Group justify="flex-end">
                        <Button
                            type="button"
                            variant="default"
                            leftSection={<RotateCcw size={16} />}
                            onClick={clearFilters}
                        >
                            Clear filters
                        </Button>

                        <Button
                            type="submit"
                            leftSection={<Search size={16} />}
                        >
                            Apply filters
                        </Button>
                    </Group>
                </Stack>
            </form>
        </Card>
    )
}