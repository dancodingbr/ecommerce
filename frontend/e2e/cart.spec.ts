import { test, expect } from '@playwright/test';

test.describe('Cart', () => {
  test('cart page is accessible when navigated to', async ({ page }) => {
    await page.goto('/cart');
    await expect(page.locator('body')).toBeVisible();
  });
});
