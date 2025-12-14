import { test, expect } from '@playwright/test';

test('Create Lobby Page functionality', async ({ page }) => {
    // Step 1: Navigate to the login page and log in
  await page.goto('http://localhost:5173/login');

  const usernameInput = page.getByPlaceholder('Enter your username');
  const passwordInput = page.getByPlaceholder('Enter your password');
  const loginButton = page.getByRole('button', { name: 'Sign In' });


  await usernameInput.fill('dawtest');
  await passwordInput.fill('password');
  await loginButton.click();

    await page.waitForURL('http://localhost:5173/');
    const playButton = page.getByRole('button', { name: 'Play' });
    await playButton.click();
    await expect(page).toHaveURL('http://localhost:5173/play');

    // Step 2: Wait for navigation to the play page and go to Create Lobby page
    const createLobbyButton = page.getByRole('button', { name: 'Create New Lobby' });
    await createLobbyButton.click();
    await expect(page).toHaveURL('http://localhost:5173/create-lobby');

    // Step 3: Fill in the lobby creation form
    const lobbyNameField = page.locator('input[id="description"]');
    const maxRoundsField = page.locator('input[id="numberRounds"]');
    const maxPlayersField = page.locator('input[id="maxPlayers"]');
    await expect(lobbyNameField).toBeVisible();
    await expect(maxRoundsField).toBeVisible();
    await expect(maxPlayersField).toBeVisible();
    await lobbyNameField.fill('Test Lobby');
    await maxRoundsField.fill('2');
    await maxPlayersField.fill('2');
    

    // Step 4: Submit the form and verify lobby creation
    const createButton = page.getByRole('button', { name: 'Create Lobby' });
    await expect(createButton).toBeEnabled();
    await createButton.click();
    await expect(page).toHaveURL(/\/lobby\/\d+/);

});