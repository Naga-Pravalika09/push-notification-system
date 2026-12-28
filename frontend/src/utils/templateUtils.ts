import type {
    TemplateRequest,
    TemplateVariables,
} from '../types/template'

const placeholderPattern = /\{\{([a-zA-Z0-9_]+)\}\}/g

// Extract unique variables from all template fields.
export function extractVariables(
    template: TemplateRequest,
): string[] {
    const content = [
        template.title,
        template.body,
        template.linkUrl ?? '',
    ].join(' ')

    const matches = Array.from(
        content.matchAll(placeholderPattern),
    )

    return [...new Set(matches.map((match) => match[1]))]
}

// Substitute sample values for the live preview.
export function renderTemplate(
    text: string,
    variables: TemplateVariables,
): string {
    return text.replace(
        placeholderPattern,
        (match: string, key: string) => {
            return Object.hasOwn(variables, key) &&
            variables[key].trim()
                ? variables[key]
                : match
        },
    )
}

// Detect incomplete or malformed placeholders.
export function hasInvalidPlaceholder(
    value: string,
): boolean {
    const remaining = value.replace(placeholderPattern, '')

    return remaining.includes('{') || remaining.includes('}')
}

// Validate notification links before submission.
export function isValidLink(value: string): boolean {
    if (!value.trim()) {
        return true
    }

    try {
        const sampleUrl = value.replace(
            placeholderPattern,
            'sample',
        )

        const url = new URL(sampleUrl)

        return (
            url.protocol === 'https:' &&
            Boolean(url.hostname) &&
            !/\s/.test(sampleUrl)
        )
    } catch {
        return false
    }
}