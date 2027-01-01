
import { test, expect } from '@playwright/test';
import { loginAsOps, local, secretLabel } from './helpers.js';

test.describe('Login page', () => {

    test('should display the login form', async ({ page }) => {
        await page.goto('/login');

        await expect(
            page.getByRole('heading', { name: 'Welcome back' })
        ).toBeVisible();

        if (!local) await expect(page.getByLabel('Email address')).toBeVisible();

        await expect(
            page.getByLabel(secretLabel, { exact: true })
        ).toBeVisible();

        await expect(
            page.getByRole('button', { name: 'Sign in' })
        ).toBeVisible();
    });

    test('should prevent submission when credentials are empty', async ({ page }) => {
        await page.goto('/login');

        const email = page.getByLabel(local ? secretLabel : 'Email address', { exact: true });

        await page.getByRole('button', { name: 'Sign in' }).click();

        await expect(email).toBeFocused();

        const isInvalid = await email.evaluate((element) => {
            return element.matches(':invalid');
        });

        expect(isInvalid).toBe(true);
    });

    test('should log in successfully as an OPS user', async ({ page }) => {
        await loginAsOps(page);

        await expect(
            page.getByText('Operations User').first()
        ).toBeVisible();

        await expect(
            page.getByText('OPS', { exact: true }).first()
        ).toBeVisible();
    });

});
