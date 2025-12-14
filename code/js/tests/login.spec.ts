import { test, expect } from '@playwright/test';

test.describe('test login form', () => {
    test('should display login form and handle successful login', async ({ page }) => {
        // Navigate to the login page
        await page.goto('http://localhost:5173/login');

        // Ensure the login form is displayed
        const usernameInput = page.getByPlaceholder('Enter your username');
        const passwordInput = page.getByPlaceholder('Enter your password');
        const loginButton = page.getByRole('button', { name: 'Sign In' });

        await expect(usernameInput).toBeVisible();
        await expect(passwordInput).toBeVisible();
        await expect(loginButton).toBeVisible();

        // Simulate user input
        await usernameInput.fill('dawtest');
        await passwordInput.fill('password');
        await loginButton.click();

        await expect(page).toHaveURL('http://localhost:5173/home');

    });

    test('check if sign up button is working', async ({ page }) => {
        // Navigate to the login page
        await page.goto('http://localhost:5173/login');

        // Ensure the sign up link is displayed
        const registerLink = page.getByRole('link', { name: 'Sign up' });
        await expect(registerLink).toBeVisible();

        await registerLink.click();

        await expect(page).toHaveURL('http://localhost:5173/register');
    });
});