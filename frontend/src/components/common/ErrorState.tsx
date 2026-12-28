import { Alert, Button, Stack } from '@mantine/core'
import { AlertCircle, RefreshCw } from 'lucide-react'

interface ErrorStateProps {
    message: string
    onRetry: () => void
}

export default function ErrorState({
                                       message,
                                       onRetry,
                                   }: ErrorStateProps) {
    return (
        <Alert
            color="red"
            title="Unable to load data"
            icon={<AlertCircle size={18} />}
        >
            <Stack gap="sm" align="flex-start">
                {message}

                <Button
                    size="xs"
                    color="red"
                    variant="light"
                    leftSection={<RefreshCw size={14} />}
                    onClick={onRetry}
                >
                    Try again
                </Button>
            </Stack>
        </Alert>
    )
}