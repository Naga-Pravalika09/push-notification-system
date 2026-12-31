
import { test, expect } from '@playwright/test';

test.describe('Template management', () => {
    test('OPS user can create, edit and delete a template', async ({ page }) => {
        const email = process.env.E2E_EMAIL;
        const password = process.env.E2E_PASSWORD;

        expect(email).toBeTruthy();
        expect(password).toBeTruthy();

        // 1. Log in as an OPS user.
        await page.goto('/login');

        await page.getByRole('textbox', { name: 'Email address' })
            .fill(email!);

        await page.getByRole('textbox', { name: 'Password' })
            .fill(password!);

        await page.getByRole('button', { name: 'Sign in' }).click();

        await expect(page).toHaveURL(/\/dashboard$/, {
            timeout: 15000,
        });

        // 2. Open Templates.
        await page.goto('/templates');

        await expect(
        page.getByRole('heading', { name: 'Templates', exact: true })
        ).toBeVisible();

        // Use a unique name to avoid conflicts with existing records.
        const templateName = `e2e-test-${Date.now()}`;

        // 3. Create a template.
        await page.getByRole('button', { name: 'New template' }).click();

        await expect(
            page.getByRole('heading', { name: 'Create template' })
        ).toBeVisible();

        await page.getByRole('textbox', { name: 'Template name' })
            .fill(templateName);

        await page.getByRole('textbox', { name: 'Notification title' })
            .fill('E2E Original Notification');

        await page.getByRole('textbox', { name: 'Notification body' })
            .fill('This notification was created by Playwright.');

        await page.getByRole('button', { name: 'Create template' }).click();

        const templateRow = page.getByRole('row').filter({
            hasText: templateName,
        });

        await expect(templateRow).toBeVisible();

        // 4. Edit the template.
        await templateRow.getByRole('button', {
            name: `Edit ${templateName}`,
        }).click();

        await expect(
            page.getByRole('heading', { name: 'Edit template' })
        ).toBeVisible();

        await page.getByRole('textbox', { name: 'Notification title' })
            .fill('E2E Updated Notification');

        await page.getByRole('button', { name: 'Save changes' }).click();

        await expect(templateRow).toContainText('E2E Updated Notification');

        // 5. Delete the template.
        await templateRow.getByRole('button', {
            name: `Delete ${templateName}`,
        }).click();

        await expect(
            page.getByRole('heading', { name: 'Delete template' })
        ).toBeVisible();

        await page.getByRole('button', {
            name: 'Delete',
            exact: true,
        }).click();

        await expect(templateRow).toHaveCount(0);
    });
});
