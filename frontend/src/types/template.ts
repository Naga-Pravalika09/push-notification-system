// Request shared by create and update operations.
export interface TemplateRequest {
    name: string
    title: string
    body: string
    linkUrl: string | null
}

export interface TemplateResponse extends TemplateRequest {
    id: number
    createdAt: string
    updatedAt: string
}

export type TemplateVariables = Record<string, string>