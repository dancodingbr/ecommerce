import { test, expect } from '@playwright/test';

test.describe('Authentication', () => {
  test('login page renders form elements', async ({ page }) => {
    await page.goto('/login');
    await expect(page.locator('input[type="text"], input[name="username"]')).toBeVisible();
    await expect(page.locator('input[type="password"]')).toBeVisible();
    await expect(page.locator('button[type="submit"], button:has-text("Login")')).toBeVisible();
  });

  test('invalid credentials show error message', async ({ page }) => {
    await page.goto('/login');
    await page.fill('input[type="text"], input[name="username"]', 'invalid_user');
    await page.fill('input[type="password"]', 'wrong_password');
    await page.click('button[type="submit"], button:has-text("Login")');
    // Error message should appear (either from API response or form validation)
    await expect(page.locator('text=/error|invalid|wrong|failed/i')).toBeVisible({ timeout: 5000 });
  });
});
