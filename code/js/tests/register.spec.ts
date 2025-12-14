import { test, expect } from '@playwright/test';

test('test register form', async ({ page }) => {
    // Navigate to the register page
    await page.goto('http://localhost:5173/register');

    // Locate elements using placeholder text (since inputs don't have name attributes)
    const usernameField = page.locator('input[placeholder="Choose a username"]');
    const passwordField = page.locator('input[placeholder="Create a strong password"]');
    const inviteCodeField = page.locator('input[placeholder="Enter invite code "]');
    const registerButton = page.getByRole('button', { name: 'Sign Up' });

    // Verify form fields are visible
    await expect(usernameField).toBeVisible();
    await expect(passwordField).toBeVisible();
    await expect(inviteCodeField).toBeVisible();
    await expect(registerButton).toBeVisible();

    // Fill out the form
    await usernameField.fill('dawtest');
    await passwordField.fill('password');
    await inviteCodeField.fill('sample-invite-code');

    // Submit the form
    await registerButton.click();

});
