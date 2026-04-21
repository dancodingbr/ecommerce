import { test, expect } from '@playwright/test';

const REGISTER_TIMEOUT = 30000;

// Generates a unique user per test run to avoid conflicts with existing Keycloak users
function uniqueUser() {
  const suffix = Date.now();
  return {
    firstName: 'Test',
    lastName: 'User',
    username: `testuser_${suffix}`,
    email: `testuser_${suffix}@example.com`,
    password: 'Password1!',
  };
}

test.describe('Registration', () => {

  test('register page renders all form fields and Create Account button', async ({ page }) => {
    await page.goto('/register');
    await expect(page.locator('input[placeholder="John"]')).toBeVisible();
    await expect(page.locator('input[placeholder="Doe"]')).toBeVisible();
    await expect(page.locator('input[placeholder="johndoe123"]')).toBeVisible();
    await expect(page.locator('input[type="email"]')).toBeVisible();
    await expect(page.locator('input[type="password"]')).toBeVisible();
    await expect(page.locator('button[type="submit"]')).toBeVisible();
  });

  test('Create Account button is disabled when form is empty', async ({ page }) => {
    await page.goto('/register');
    await expect(page.locator('button[type="submit"]')).toBeDisabled();
  });

  test('Create Account button stays disabled when password is shorter than 8 characters', async ({ page }) => {
    const user = uniqueUser();
    await page.goto('/register');
    await page.fill('input[placeholder="John"]', user.firstName);
    await page.fill('input[placeholder="Doe"]', user.lastName);
    await page.fill('input[placeholder="johndoe123"]', user.username);
    await page.fill('input[type="email"]', user.email);
    await page.fill('input[type="password"]', 'short');
    await expect(page.locator('button[type="submit"]')).toBeDisabled();
  });

  test('Create Account button enables once all required fields are filled', async ({ page }) => {
    const user = uniqueUser();
    await page.goto('/register');
    await page.fill('input[placeholder="John"]', user.firstName);
    await page.fill('input[placeholder="Doe"]', user.lastName);
    await page.fill('input[placeholder="johndoe123"]', user.username);
    await page.fill('input[type="email"]', user.email);
    await page.fill('input[type="password"]', user.password);
    await expect(page.locator('button[type="submit"]')).toBeEnabled();
  });

  test('successful registration shows success toast and redirects to login', async ({ page }) => {
    const user = uniqueUser();
    await page.goto('/register');
    await page.fill('input[placeholder="John"]', user.firstName);
    await page.fill('input[placeholder="Doe"]', user.lastName);
    await page.fill('input[placeholder="johndoe123"]', user.username);
    await page.fill('input[type="email"]', user.email);
    await page.fill('input[type="password"]', user.password);
    await page.click('button[type="submit"]');

    await expect(page.locator('text=User created successfully')).toBeVisible({ timeout: REGISTER_TIMEOUT });
    await expect(page).toHaveURL(/login/, { timeout: REGISTER_TIMEOUT });
  });

  test('newly registered user can log in immediately after registration', async ({ page }) => {
    const user = uniqueUser();

    // Register
    await page.goto('/register');
    await page.fill('input[placeholder="John"]', user.firstName);
    await page.fill('input[placeholder="Doe"]', user.lastName);
    await page.fill('input[placeholder="johndoe123"]', user.username);
    await page.fill('input[type="email"]', user.email);
    await page.fill('input[type="password"]', user.password);
    await page.click('button[type="submit"]');
    await page.waitForURL(/login/, { timeout: REGISTER_TIMEOUT });

    // Login with the new credentials
    await page.fill('input#username', user.username);
    await page.fill('input#password', user.password);
    await page.locator('button[type="submit"]').click({ noWaitAfter: true });
    await expect(page).toHaveURL(/products/, { timeout: REGISTER_TIMEOUT });
  });

});
