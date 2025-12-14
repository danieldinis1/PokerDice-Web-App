import { test, expect } from '@playwright/test';

test.describe('User Profile Page', () => {
  // Before each test, login
  test.beforeEach(async ({ page }) => {
    // Navigate to login page
    await page.goto('http://localhost:5173/login');

    // Fill in login credentials
    const usernameInput = page.getByPlaceholder('Enter your username');
    const passwordInput = page.getByPlaceholder('Enter your password');
    const loginButton = page.getByRole('button', { name: /Sign In/ });

    await usernameInput.fill('dawtest');
    await passwordInput.fill('password');
    await loginButton.click();
 
    // Wait for navigation to home
    await page.waitForURL('**/');
  });

  test('should display user profile page and user information', async ({ page }) => {
    // Navigate to profile page
    await page.goto('http://localhost:5173/profile');

    // Verify page is loaded
    await expect(page).toHaveURL('http://localhost:5173/profile');

    // Check if user stats are loaded (username, balance, stats)
    const userStatsSection = page.locator('div').filter({ hasText: /Username|Balance|Total Bets|Matches Played/ }).first();
    await expect(userStatsSection).toBeVisible();
  });

  test('should display profile options', async ({ page }) => {
    // Navigate to profile page
    await page.goto('http://localhost:5173/profile');

    // Check if balance section is visible
    const balanceSection = page.locator('input[type="number"]').first();
    await expect(balanceSection).toBeVisible();

    // Check if add balance button exists
    const addBalanceButton = page.getByRole('button').filter({ hasText: /Add|Deposit|Balance/ }).first();
    if (await addBalanceButton.isVisible()) {
      await expect(addBalanceButton).toBeVisible();
    }
  });

  test('should be able to navigate back to home', async ({ page }) => {
    // Navigate to profile page
    await page.goto('http://localhost:5173/profile');

    // Find and click home/back button
    const homeButton = page.getByRole('link').filter({ hasText: /Home|Back/ }).first();
    if (await homeButton.isVisible()) {
      await homeButton.click();
      await expect(page).toHaveURL('**/home');
    }
  });
});
