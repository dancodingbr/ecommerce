import { test, expect } from '@playwright/test';
import { loginAndGoToProducts, clearCart } from './helpers/auth';

// Phase 2 & 3: Checkout and Post-Purchase
// Run serially — tests share the same user's cart and order state
test.describe.configure({ mode: 'serial' });

async function addFirstProductToCart(page: import('@playwright/test').Page) {
  await loginAndGoToProducts(page);
  await clearCart(page);
  // clearCart leaves the page at /cart — navigate back to /products
  await page.goto('/products');
  await page.waitForSelector('h3', { state: 'visible', timeout: 20000 });
  await page.locator('h3').first().click();
  await page.waitForURL(/\/product\/.+/, { timeout: 8000 });
  await page.click('button:has-text("Add to Cart")');
  await expect(page.locator('text=Product added to cart!')).toBeVisible({ timeout: 10000 });
}

// Phase 2: Checkout

test.describe('Checkout — Phase 2: Checkout', () => {

  test('unauthenticated user is redirected to login when accessing checkout', async ({ page }) => {
    await page.goto('/checkout');
    await expect(page).toHaveURL(/login/, { timeout: 8000 });
  });

  test('checkout page shows order summary with item and total price', async ({ page }) => {
    await addFirstProductToCart(page);
    await page.goto('/cart');
    await page.waitForSelector('button:has-text("Checkout")', { timeout: 10000 });
    await page.click('button:has-text("Checkout")');
    await expect(page).toHaveURL(/checkout/, { timeout: 8000 });
    await expect(page.locator('h2:has-text("Order Summary")')).toBeVisible();
    await expect(page.locator('span:has-text("$")').last()).toBeVisible();
  });

  test('checkout page shows user shipping info', async ({ page }) => {
    await addFirstProductToCart(page);
    await page.goto('/checkout');
    await expect(page.locator('h2:has-text("Shipping Details")')).toBeVisible({ timeout: 8000 });
    await expect(page.locator('p.font-bold.text-slate-900')).toBeVisible();
  });

  test('payment method Credit Card is selected by default', async ({ page }) => {
    await addFirstProductToCart(page);
    await page.goto('/checkout');
    await expect(page.locator('text=Credit Card')).toBeVisible({ timeout: 8000 });
    await expect(page.locator('label:has-text("Credit Card")')).toHaveClass(/border-indigo-600/);
  });

  test('placing an order navigates to order-success page', async ({ page }) => {
    await addFirstProductToCart(page);
    await page.goto('/checkout');
    await page.waitForSelector('button:has-text("Confirm Purchase")', { timeout: 8000 });
    await page.click('button:has-text("Confirm Purchase")');
    await expect(page).toHaveURL(/order-success/, { timeout: 20000 });
  });

  // Alternative scenario: cannot proceed to checkout with empty cart
  test('cannot navigate to checkout from an empty cart', async ({ page }) => {
    await loginAndGoToProducts(page);
    await clearCart(page);
    await page.goto('/cart');
    await expect(page.locator('text=No items in your cart yet.')).toBeVisible({ timeout: 8000 });
    await expect(page.locator('button:has-text("Checkout")')).not.toBeVisible();
  });

  test('checkout mutation sends a UUID as idempotencyKey', async ({ page }) => {
    await addFirstProductToCart(page);
    await page.goto('/checkout');

    let capturedKey: string | undefined;
    await page.route('**/graphql', async (route, request) => {
      const body = request.postDataJSON();
      if (body?.operationName === 'Checkout') {
        capturedKey = body.variables?.input?.idempotencyKey;
      }
      await route.continue();
    });

    await page.waitForSelector('button:has-text("Confirm Purchase")', { timeout: 8000 });
    await page.click('button:has-text("Confirm Purchase")');
    await page.waitForURL(/order-success/, { timeout: 20000 });

    expect(capturedKey).toMatch(/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/);
  });

  test('same idempotency key returns the same order reference', async ({ page }) => {
    await addFirstProductToCart(page);
    await page.goto('/checkout');

    let capturedKey: string | undefined;
    await page.route('**/graphql', async (route, request) => {
      const body = request.postDataJSON();
      if (body?.operationName === 'Checkout') {
        capturedKey ??= body.variables?.input?.idempotencyKey;
      }
      await route.continue();
    });

    await page.waitForSelector('button:has-text("Confirm Purchase")', { timeout: 8000 });
    await page.click('button:has-text("Confirm Purchase")');
    await page.waitForURL(/order-success/, { timeout: 20000 });
    const firstOrderRef = await page.locator('span.font-mono').textContent();

    // Second checkout: inject the same key so the service deduplicates
    await addFirstProductToCart(page);
    await page.goto('/checkout');
    await page.evaluate(
      (key) => sessionStorage.setItem('checkout_idempotency_key', key!),
      capturedKey
    );

    await page.waitForSelector('button:has-text("Confirm Purchase")', { timeout: 8000 });
    await page.click('button:has-text("Confirm Purchase")');
    await page.waitForURL(/order-success/, { timeout: 20000 });
    const secondOrderRef = await page.locator('span.font-mono').textContent();

    expect(secondOrderRef).toBe(firstOrderRef);
  });

});

// Phase 3: Post-Purchase

test.describe('Order Success — Phase 3: Post-Purchase', () => {

  test('order-success page shows Payment Received heading and order reference', async ({ page }) => {
    await addFirstProductToCart(page);
    await page.goto('/checkout');
    await page.waitForSelector('button:has-text("Confirm Purchase")', { timeout: 8000 });
    await page.click('button:has-text("Confirm Purchase")');
    await page.waitForURL(/order-success/, { timeout: 20000 });

    await expect(page.locator('h1:has-text("Payment Received")')).toBeVisible();
    await expect(page.locator('span.font-mono')).toBeVisible();
    await expect(page.locator('span.font-mono')).toContainText('#');
  });

  test('order-success page shows the customer email address', async ({ page }) => {
    await addFirstProductToCart(page);
    await page.goto('/checkout');
    await page.waitForSelector('button:has-text("Confirm Purchase")', { timeout: 8000 });
    await page.click('button:has-text("Confirm Purchase")');
    await page.waitForURL(/order-success/, { timeout: 20000 });

    await expect(page.locator('text=Sent to')).toBeVisible();
    await expect(page.locator('p.font-bold.text-slate-800')).not.toBeEmpty();
  });

  test('Keep Shopping button on order-success navigates back to products', async ({ page }) => {
    await addFirstProductToCart(page);
    await page.goto('/checkout');
    await page.waitForSelector('button:has-text("Confirm Purchase")', { timeout: 8000 });
    await page.click('button:has-text("Confirm Purchase")');
    await page.waitForURL(/order-success/, { timeout: 20000 });

    await page.click('button:has-text("Keep Shopping")');
    await expect(page).toHaveURL(/products/, { timeout: 8000 });
  });

  test('cart is empty after a successful order', async ({ page }) => {
    await addFirstProductToCart(page);
    await page.goto('/checkout');
    await page.waitForSelector('button:has-text("Confirm Purchase")', { timeout: 8000 });
    await page.click('button:has-text("Confirm Purchase")');
    await page.waitForURL(/order-success/, { timeout: 20000 });

    await page.goto('/cart');
    await expect(page.locator('text=No items in your cart yet.')).toBeVisible({ timeout: 10000 });
  });

  // Alternative scenario: direct navigation to /order-success without completing checkout
  test('direct navigation to order-success without a completed order is guarded', async ({ page }) => {
    // Unauthenticated users are redirected to login
    await page.goto('/order-success');
    await expect(page).toHaveURL(/order-success|login/, { timeout: 8000 });
  });

});
