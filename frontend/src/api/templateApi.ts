import { apiClient } from './apiClient'

import type {
    TemplateRequest,
    TemplateResponse,
} from '../types/template'

import type { PageResponse } from '../types/page'

const endpoint = '/push-templates'

// Retrieve a page of active templates.
export async function getTemplates(
    page = 0,
    size = 10,
): Promise<PageResponse<TemplateResponse>> {
    const response = await apiClient.get<
        PageResponse<TemplateResponse>
    >(endpoint, {
        params: { page, size },
    })

    return response.data
}

// Retrieve one template by its database ID.
export async function getTemplateById(
    id: number,
): Promise<TemplateResponse> {
    const response = await apiClient.get<TemplateResponse>(
        `${endpoint}/${id}`,
    )

    return response.data
}

// Create a reusable notification template.
export async function createTemplate(
    request: TemplateRequest,
): Promise<TemplateResponse> {
    const response = await apiClient.post<TemplateResponse>(
        endpoint,
        request,
    )

    return response.data
}

// Update an existing template.
export async function updateTemplate(
    id: number,
    request: TemplateRequest,
): Promise<TemplateResponse> {
    const response = await apiClient.put<TemplateResponse>(
        `${endpoint}/${id}`,
        request,
    )

    return response.data
}

// Remove the template from active use.
export async function deleteTemplate(
    id: number,
): Promise<void> {
    await apiClient.delete(`${endpoint}/${id}`)
}