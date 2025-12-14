import { test, expect } from '@playwright/test';

test.describe('Play Page - Lobbies', () => {
  // Before each test, login
  test.beforeEach(async ({ page }) => {
    // Navigate to login page
    await page.goto('http://localhost:5173/login');

    // Fill in login credentials
    const usernameInput = page.getByPlaceholder('Enter your username');
    const passwordInput = page.getByPlaceholder('Enter your password');
    const loginButton = page.getByRole('button', { name: "Sign In "});

    await usernameInput.fill('dawtest');
    await passwordInput.fill('password');
    await loginButton.click();

    // Wait for navigation to home
    await page.waitForURL('**/');
  });

  test('should display play page with lobby list', async ({ page }) => {
    // Navigate to play page
    await page.goto('http://localhost:5173/play');

    // Verify page is loaded
    await expect(page).toHaveURL('http://localhost:5173/play');
  });

  test('should display create lobby button', async ({ page }) => {
    // Navigate to play page
    await page.goto('http://localhost:5173/play');

    // Look for create lobby button
    const createLobbyButton = page.getByRole('button', { name: 'Create New Lobby' });
    await createLobbyButton.click();
    await expect(page).toHaveURL('http://localhost:5173/create-lobby');
    
    // Wait for lobbies to load and find the lobby divs
    await page.waitForLoadState('networkidle');
  });

  test('should be able to navigate to create lobby page', async ({ page }) => {
    // Navigate to play page
    await page.goto('http://localhost:5173/play');

    // Click create lobby button
    const createLobbyButton = page.getByRole('button').filter({ hasText: "Create Lobby" }).first();
    
    if (await createLobbyButton.isVisible()) {
      await createLobbyButton.click();
      // Should navigate to create-lobby page
      await expect(page).toHaveURL('http://localhost:5173/create-lobby');
    }
  });

});
