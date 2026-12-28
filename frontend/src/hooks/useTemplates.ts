import {
    useMutation,
    useQuery,
    useQueryClient,
} from '@tanstack/react-query'

import {
    createTemplate,
    deleteTemplate,
    getTemplates,
    updateTemplate,
} from '../api/templateApi'

import type { TemplateRequest } from '../types/template'

interface SaveTemplateInput {
    id?: number
    request: TemplateRequest
}

// Cache each page of templates independently.
export function useTemplates(page = 0, size = 10) {
    return useQuery({
        queryKey: ['templates', page, size],
        queryFn: () => getTemplates(page, size),
    })
}

// Handle both template creation and editing.
export function useSaveTemplate() {
    const queryClient = useQueryClient()

    return useMutation({
        mutationFn: ({ id, request }: SaveTemplateInput) => {
            if (id !== undefined) {
                return updateTemplate(id, request)
            }

            return createTemplate(request)
        },

        onSuccess: () =>
            queryClient.invalidateQueries({
                queryKey: ['templates'],
            }),
    })
}

// Refresh cached templates after deletion.
export function useDeleteTemplate() {
    const queryClient = useQueryClient()

    return useMutation({
        mutationFn: deleteTemplate,

        onSuccess: () =>
            queryClient.invalidateQueries({
                queryKey: ['templates'],
            }),
    })
}