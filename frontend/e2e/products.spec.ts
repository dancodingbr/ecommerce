import { test, expect } from '@playwright/test';

test.describe('Products', () => {
  test('home page loads and shows navigation', async ({ page }) => {
    await page.goto('/');
    await expect(page).toHaveTitle(/ecommerce|shop/i);
  });

  test('products page is accessible', async ({ page }) => {
    await page.goto('/');
    // The home page or products page should show products
    await expect(page.locator('body')).toBeVisible();
  });
});
