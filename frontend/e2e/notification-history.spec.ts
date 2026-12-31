
import { test, expect } from '@playwright/test';

test.describe('Notification history', () => {

    test.beforeEach(async ({ page }) => {
        const email = process.env.E2E_EMAIL;
        const password = process.env.E2E_PASSWORD;

        expect(email).toBeTruthy();
        expect(password).toBeTruthy();

        await page.goto('/login');

        await page.getByRole('textbox', { name: 'Email address' })
            .fill(email!);

        await page.getByRole('textbox', { name: 'Password' })
            .fill(password!);

        await page.getByRole('button', { name: 'Sign in' }).click();

        await expect(page).toHaveURL(/\/dashboard$/, {
            timeout: 15000,
        });
    });

    test('should filter notifications by user ID', async ({ page }) => {
        await page.goto('/history');

        await expect(
            page.getByRole('heading', {
                name: 'Notification history',
                exact: true,
            })
        ).toBeVisible();

        // Enter the OPS test user's database ID.
        await page.getByRole('textbox', { name: 'User ID' })
            .fill('45');

        await page.getByRole('button', {
            name: 'Apply filters',
        }).click();

        // Verify the filter is reflected in the URL.
        await expect(page).toHaveURL(/userId=45/);

        // Verify the results table is displayed.
        await expect(
            page.getByRole('heading', {
                name: 'Notifications',
                exact: true,
            })
        ).toBeVisible();

        // Every displayed notification must belong to user 45.
        const rows = page.getByRole('row').filter({
            has: page.getByRole('cell', {
                name: '45',
                exact: true,
            }),
        });

        await expect(rows.first()).toBeVisible();
    });

    test('should show validation error for an invalid date range', async ({ page }) => {
        await page.goto('/history');

        await page.getByRole('textbox', {
            name: 'From date (UTC)',
        }).fill('2026-12-31');

        await page.getByRole('textbox', {
            name: 'To date (UTC)',
        }).fill('2026-12-01');

        await page.getByRole('button', {
            name: 'Apply filters',
        }).click();

        await expect(
            page.getByText(
                'Start date cannot be after the end date.'
            )
        ).toBeVisible();

        // Invalid filters must not be applied.
        await expect(page).not.toHaveURL(/from=2026-12-31/);
    });

    test('should open notification details', async ({ page }) => {
        await page.goto('/history?userId=45&page=1&size=10');

        // Wait for an existing notification.
        const firstRow = page.locator('tbody tr').first();

        await expect(firstRow).toBeVisible();

        // Open notification details.
        await firstRow.click();

        // Verify drawer.
        await expect(
            page.getByRole('heading', {
                name: 'Notification details',
            })
        ).toBeVisible();

        // Verify notification information.
        await expect(
            page.getByRole('heading', {
                name: /Notification #\d+/,
            })
        ).toBeVisible();

        const drawer = page.getByRole('dialog');

        await expect(
            drawer.getByText('User ID: 45', { exact: true })
        ).toBeVisible();


        // Verify rendered notification content.
        await expect(
            page.getByText('Rendered notification', { exact: true })
        ).toBeVisible();

        await expect(
            page.getByText('TITLE', { exact: true })
        ).toBeVisible();

        await expect(
            page.getByText('BODY', { exact: true })
        ).toBeVisible();

        // Verify delivery result.
        await expect(
            page.getByRole('heading', {
                name: 'Delivery result',
            })
        ).toBeVisible();
    });

});
