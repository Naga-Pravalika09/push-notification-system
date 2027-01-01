import { expect, type Page } from '@playwright/test'

export const local = process.env.VITE_AUTH_MODE === 'local'
export const secretLabel = local ? 'Development JWT' : 'Password'
export async function loginAsOps(page: Page) {
    const password = local ? process.env.E2E_JWT : process.env.E2E_PASSWORD
    expect(password, 'Configure the E2E login token or password').toBeTruthy()
    await page.goto('/login')
    if (!local) {
        expect(process.env.E2E_EMAIL).toBeTruthy()
        await page.getByLabel('Email address').fill(process.env.E2E_EMAIL!)
    }
    await page.getByLabel(secretLabel, { exact: true }).fill(password!)
    await page.getByRole('button', { name: 'Sign in' }).click()
    await expect(page).toHaveURL(/\/dashboard$/, { timeout: 15000 })
}

export async function seedDevice(page: Page) {
    if (!local) return // Firebase E2E requires a provisioned test device.
    const response = await page.request.post('/api/devices', {
        headers: { Authorization: `Bearer ${process.env.E2E_JWT}` },
        data: { token: 'mock-e2e-ops', platform: 'WEB' },
    })
    expect(response.status()).toBe(201)
}

export async function createNotification(page: Page, title: string) {
    await seedDevice(page)
    await page.goto('/send')
    await page.getByText('Custom', { exact: true }).click()
    await page.getByLabel('User ID').fill('45')
    await page.getByLabel('Notification title').fill(title)
    await page.getByLabel('Notification body').fill('Testing notification delivery.')
    await page.getByRole('button', { name: 'Send notification' }).click()
    await expect(page.getByRole('heading', { name: 'Delivery result' })).toBeVisible({ timeout: 15000 })
    await expect(page.getByText(/Notification ID: #\d+/)).toBeVisible()
}
