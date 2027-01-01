
import { test, expect } from '@playwright/test';
import { loginAsOps, seedDevice } from './helpers.js';

test.describe('Send notification', () => {
    test('OPS user can send a custom notification to a user', async ({ page }) => {
        await loginAsOps(page);
        await seedDevice(page);

        // 2. Open Send notification.
        await page.goto('/send');

        await expect(
            page.getByRole('heading', {
                name: 'Send notification',
                exact: true,
            })
        ).toBeVisible();

        // 3. Select Custom message.
        await page.getByText('Custom', { exact: true }).click();

        // 4. Enter recipient and notification content.
        await page.getByRole('textbox', { name: 'User ID' })
            .fill('45');

        await page.getByRole('textbox', { name: 'Notification title' })
            .fill('Playwright E2E Test');

        await page.getByRole('textbox', { name: 'Notification body' })
            .fill('This notification was sent by an automated E2E test.');

        // 5. Submit notification.
        await page.getByRole('button', {
            name: 'Send notification',
        }).click();

        // 6. Verify that the backend created a notification.
        await expect(
            page.getByRole('heading', { name: 'Delivery result' })
        ).toBeVisible({ timeout: 15000 });

        // Verify that a notification ID was returned.
        await expect(
            page.getByText(/Notification ID: #\d+/)
        ).toBeVisible();

// Verify that delivery tracking returned a valid status.


        const resultCard = page
            .getByRole('heading', { name: 'Delivery result' })
            .locator('..')
            .locator('..');

        await expect(
            resultCard.getByText('Status', { exact: true })
        ).toBeVisible();

        const statusRow = resultCard
            .getByText('Status', { exact: true })
            .locator('..');

        await expect(
            statusRow.getByText('SENT', { exact: true })
        ).toBeVisible({ timeout: 20000 });

        // Verify that the attempt count is displayed.
        await expect(
            page.getByText(/Attempts: \d+/).first()
        ).toBeVisible();
    });


});
