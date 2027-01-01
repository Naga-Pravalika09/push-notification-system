import { test, expect } from '@playwright/test'
import { local, loginAsOps } from './helpers.js'

test('mock device is refreshed and removed before logout', async ({ page }) => {
    test.skip(!local, 'Mock mode only; real FCM requires a separate browser test')
    await loginAsOps(page)
    await page.goto('/devices')
    await page.getByRole('button', { name: 'Register or refresh mock device' }).click()
    await expect(page.getByText('Browser registered successfully')).toBeVisible()
    const text = await page.getByText(/Device ID: \d+/).innerText()
    const id = Number(text.match(/Device ID: (\d+)/)?.[1])
    expect(id).toBeGreaterThan(0)
    await page.reload()
    await page.getByRole('button', { name: 'Register or refresh mock device' }).click()
    await expect(page.getByText(`Device ID: ${id}`, { exact: false })).toBeVisible()
    await page.getByRole('button', { name: 'Sign out', exact: true }).click()
    await expect(page).toHaveURL(/\/login$/)
    const response = await page.request.delete(`/api/devices/${id}`, {
        headers: { Authorization: `Bearer ${process.env.E2E_JWT}` },
    })
    expect(response.status()).toBe(404)
})
