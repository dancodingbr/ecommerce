import { test, expect } from '@playwright/test';
import { loginAndGoToProducts, clearCart } from './helpers/auth';

// Phase 1: Adding to Cart
// Run serially — tests share the same user's cart state in Redis
test.describe.configure({ mode: 'serial' });

test.describe('Cart — Phase 1: Adding to Cart', () => {

  test.beforeEach(async ({ page }) => {
    await loginAndGoToProducts(page);
    await clearCart(page);
    // clearCart leaves the page at /cart — navigate back to /products for tests that need the catalog
    await page.goto('/products');
    await page.waitForSelector('h3', { state: 'visible', timeout: 20000 });
  });

  test('cart is empty after clearing', async ({ page }) => {
    await page.goto('/cart');
    await expect(page.locator('text=No items in your cart yet.')).toBeVisible({ timeout: 8000 });
  });

  test('adding a product from the detail page shows it in the cart', async ({ page }) => {
    await page.locator('h3').first().click();
    await page.waitForURL(/\/product\/.+/, { timeout: 8000 });
    const productName = await page.locator('h1').innerText();

    await page.click('button:has-text("Add to Cart")');
    await expect(page.locator('text=Product added to cart!')).toBeVisible({ timeout: 10000 });

    await page.goto('/cart');
    await expect(page.locator(`text=${productName.trim()}`)).toBeVisible({ timeout: 10000 });
  });

  test('cart shows Subtotal and totalPrice after adding a product', async ({ page }) => {
    await page.locator('h3').first().click();
    await page.waitForURL(/\/product\/.+/, { timeout: 8000 });
    await page.click('button:has-text("Add to Cart")');
    await expect(page.locator('text=Product added to cart!')).toBeVisible({ timeout: 10000 });

    await page.goto('/cart');
    await expect(page.locator('text=Subtotal')).toBeVisible({ timeout: 8000 });
    await expect(page.locator('span', { hasText: /^Total$/ })).toBeVisible();
    // Total price contains a dollar sign
    await expect(page.locator('span:has-text("$")').last()).toBeVisible();
  });

  test('removing an item from the cart empties it', async ({ page }) => {
    await page.locator('h3').first().click();
    await page.waitForURL(/\/product\/.+/, { timeout: 8000 });
    await page.click('button:has-text("Add to Cart")');
    await expect(page.locator('text=Product added to cart!')).toBeVisible({ timeout: 10000 });

    await page.goto('/cart');
    await page.waitForSelector('text=Subtotal', { timeout: 8000 });
    // Trash icon button
    await page.locator('button:has(svg path[d*="M19 7"])').first().click();
    await expect(page.locator('text=No items in your cart yet.')).toBeVisible({ timeout: 8000 });
  });

  test('increasing item quantity updates the cart total', async ({ page }) => {
    await page.locator('h3').first().click();
    await page.waitForURL(/\/product\/.+/, { timeout: 8000 });
    await page.click('button:has-text("Add to Cart")');
    await expect(page.locator('text=Product added to cart!')).toBeVisible({ timeout: 10000 });

    await page.goto('/cart');
    await page.waitForSelector('text=Subtotal', { timeout: 8000 });
    // Read the initial subtotal text
    const subtotalEl = page.locator('div.flex.justify-between span').filter({ hasText: '$' }).first();
    const totalBefore = await subtotalEl.innerText();

    await page.locator('button:has-text("+")').first().click();
    await page.waitForTimeout(1500);

    const totalAfter = await subtotalEl.innerText();
    expect(totalAfter).not.toEqual(totalBefore);
  });

  // Alternative scenario: Checkout button is not shown when cart is empty
  test('Checkout button is not rendered when cart is empty', async ({ page }) => {
    await page.goto('/cart');
    await expect(page.locator('text=No items in your cart yet.')).toBeVisible({ timeout: 8000 });
    await expect(page.locator('button:has-text("Checkout")')).not.toBeVisible();
  });

});
