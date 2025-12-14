import { test, expect } from '@playwright/test';

test('Home Page functionality after login', async ({ page }) => {

  await page.goto('http://localhost:5173/login');

  const usernameInput = page.getByPlaceholder('Enter your username');
  const passwordInput = page.getByPlaceholder('Enter your password');
  const loginButton = page.getByRole('button', { name: 'Sign In' });


  await usernameInput.fill('dawtest');
  await passwordInput.fill('password');
  await loginButton.click();

  await page.waitForURL('http://localhost:5173/');

  const playButton = page.getByRole('button', { name: 'Play' });
  const profileButton = page.getByRole('button', { name: 'My Profile' });
  const aboutButton = page.getByRole('button', { name: 'About Us' });

  await expect(playButton).toBeVisible();
  await expect(profileButton).toBeVisible();
  await expect(aboutButton).toBeVisible();

  const loginHiddenButton = page.getByRole('button', { name: 'Login' });
  const registerHiddenButton = page.getByRole('button', { name: 'Register' });
  await expect(loginHiddenButton).not.toBeVisible();
  await expect(registerHiddenButton).not.toBeVisible();

  await playButton.click();
  await  expect(page).toHaveURL('http://localhost:5173/play');
  await page.goto('http://localhost:5173/home');
  await profileButton.click();
  await  expect(page).toHaveURL('http://localhost:5173/profile');
  await page.goto('http://localhost:5173/home');
  await aboutButton.click();
  await  expect(page).toHaveURL('http://localhost:5173/about');

});
