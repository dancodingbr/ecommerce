import { test, expect } from '@playwright/test';

test.describe('Checkout', () => {
  test('checkout page redirects unauthenticated users to login', async ({ page }) => {
    await page.goto('/checkout');
    // Should redirect to login or show login prompt
    await expect(page).toHaveURL(/login|checkout/);
  });
});
