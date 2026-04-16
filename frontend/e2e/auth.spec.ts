import { test, expect } from '@playwright/test';
import { login, TEST_USER } from './helpers/auth';

const AUTH_TIMEOUT = 30000;

test.describe('Authentication', () => {

  test('login page renders all form elements', async ({ page }) => {
    await page.goto('/login');
    await expect(page.locator('input#username')).toBeVisible();
    await expect(page.locator('input#password')).toBeVisible();
    await expect(page.locator('button[type="submit"]')).toBeVisible();
    await expect(page.locator('button[type="submit"]')).toBeDisabled();
  });

  test('submit button enables once credentials are typed', async ({ page }) => {
    await page.goto('/login');
    await page.fill('input#username', 'someuser');
    await page.fill('input#password', 'somepass');
    await expect(page.locator('button[type="submit"]')).toBeEnabled();
  });

  test('invalid credentials show error toast', async ({ page }) => {
    await page.goto('/login');
    await page.fill('input#username', 'invalid_user');
    await page.fill('input#password', 'wrong_password');
    await page.locator('button[type="submit"]').click({ noWaitAfter: true });
    // Toast renders: <span class="text-sm font-bold">Invalid Credentials. Please try again.</span>
    await expect(page.locator('text=Invalid Credentials')).toBeVisible({ timeout: AUTH_TIMEOUT });
  });

  test('valid credentials redirect away from login to products', async ({ page }) => {
    await login(page);
    await expect(page).toHaveURL(/products/, { timeout: AUTH_TIMEOUT });
  });

  test('navigate to register page from login', async ({ page }) => {
    await page.goto('/login');
    await page.click('button:has-text("REGISTER")');
    await expect(page).toHaveURL(/register/);
  });

  // Alternative scenario: protected routes redirect unauthenticated users to login
  test('accessing cart without login redirects to login', async ({ page }) => {
    await page.goto('/cart');
    await expect(page).toHaveURL(/login/);
  });

  test('accessing checkout without login redirects to login', async ({ page }) => {
    await page.goto('/checkout');
    await expect(page).toHaveURL(/login/);
  });

  test('accessing dashboard without login redirects to login', async ({ page }) => {
    await page.goto('/dashboard');
    await expect(page).toHaveURL(/login/);
  });

});
