export type UserRole = 'OPS' | 'SUPPORT' | 'USER'

// Profile returned by the authenticated backend endpoint.
export interface CurrentUserResponse {
    id: number
    name: string
    email: string
    role: UserRole
}