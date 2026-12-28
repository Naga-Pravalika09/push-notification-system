import { createTheme, rem } from '@mantine/core'

// Centralize the application's visual design.
export const theme = createTheme({
    primaryColor: 'teal',
    primaryShade: 7,

    fontFamily: 'Inter, system-ui, sans-serif',

    defaultRadius: 'md',

    headings: {
        fontWeight: '600',

        sizes: {
            h1: {
                fontSize: rem(28),
                lineHeight: '1.3',
            },
            h2: {
                fontSize: rem(24),
                lineHeight: '1.35',
            },
            h3: {
                fontSize: rem(20),
                lineHeight: '1.4',
            },
        },
    },

    spacing: {
        xs: rem(8),
        sm: rem(12),
        md: rem(16),
        lg: rem(24),
        xl: rem(32),
    },

    radius: {
        xs: rem(4),
        sm: rem(8),
        md: rem(12),
        lg: rem(16),
        xl: rem(20),
    },
})