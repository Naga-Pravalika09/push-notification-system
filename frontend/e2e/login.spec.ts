
import { test, expect } from '@playwright/test';

test.describe('Login page', () => {

    test('should display the login form', async ({ page }) => {
        await page.goto('/login');

        await expect(
            page.getByRole('heading', { name: 'Welcome back' })
        ).toBeVisible();

        await expect(
            page.getByRole('textbox', { name: 'Email address' })
        ).toBeVisible();

        await expect(
            page.getByRole('textbox', { name: 'Password' })
        ).toBeVisible();

        await expect(
            page.getByRole('button', { name: 'Sign in' })
        ).toBeVisible();
    });

    test('should prevent submission when credentials are empty', async ({ page }) => {
        await page.goto('/login');

        const email = page.getByRole('textbox', {
            name: 'Email address',
        });

        await page.getByRole('button', { name: 'Sign in' }).click();

        await expect(email).toBeFocused();

        const isInvalid = await email.evaluate((element) => {
            return element.matches(':invalid');
        });

        expect(isInvalid).toBe(true);
    });

    test('should log in successfully as an OPS user', async ({ page }) => {
        const email = process.env.E2E_EMAIL;
        const password = process.env.E2E_PASSWORD;

        expect(email, 'E2E_EMAIL must be configured').toBeTruthy();
        expect(password, 'E2E_PASSWORD must be configured').toBeTruthy();

        await page.goto('/login');

        await page.getByRole('textbox', { name: 'Email address' })
            .fill(email!);

        await page.getByRole('textbox', { name: 'Password' })
            .fill(password!);

        await page.getByRole('button', { name: 'Sign in' }).click();

        await expect(page).toHaveURL(/\/dashboard$/, {
            timeout: 15000,
        });

        await expect(
            page.getByText('Operations User').first()
        ).toBeVisible();

        await expect(
            page.getByText('OPS', { exact: true }).first()
        ).toBeVisible();
    });

});
