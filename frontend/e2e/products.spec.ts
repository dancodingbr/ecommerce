import { test, expect } from '@playwright/test';
import { loginAndGoToProducts } from './helpers/auth';

// Phase 1: Browsing — product catalog and product details

test.describe('Products — Phase 1: Browsing', () => {

  test('home page loads with title and navigation', async ({ page }) => {
    await page.goto('/');
    await expect(page).toHaveTitle(/ecommerce|shop/i);
    await expect(page.locator('body')).toBeVisible();
  });

  test('products page shows the catalog grid', async ({ page }) => {
    await page.goto('/products');
    await page.waitForSelector('h3', { state: 'visible', timeout: 20000 });
    const productCards = page.locator('h3');
    await expect(productCards.first()).toBeVisible();
    expect(await productCards.count()).toBeGreaterThan(0);
  });

  test('product card shows name and price', async ({ page }) => {
    await page.goto('/products');
    await page.waitForSelector('h3', { state: 'visible', timeout: 20000 });
    const prices = page.locator('span.text-xl.font-black.text-slate-900');
    await expect(prices.first()).toBeVisible();
    await expect(prices.first()).toContainText('$');
  });

  test('clicking a product card opens the product detail page', async ({ page }) => {
    await page.goto('/products');
    await page.waitForSelector('h3', { state: 'visible', timeout: 20000 });
    const firstProduct = page.locator('h3').first();
    const productName = await firstProduct.innerText();
    await firstProduct.click();
    await page.waitForURL(/\/product\/.+/, { timeout: 10000 });
    await expect(page.locator('h1')).toContainText(productName.trim());
  });

  test('product detail page shows price, description and Add to Cart button', async ({ page }) => {
    await page.goto('/products');
    await page.waitForSelector('h3', { state: 'visible', timeout: 20000 });
    await page.locator('h3').first().click();
    await page.waitForURL(/\/product\/.+/, { timeout: 10000 });
    await expect(page.locator('button:has-text("Add to Cart")')).toBeVisible();
    await expect(page.locator('text=Description')).toBeVisible();
    await expect(page.locator('p.text-3xl.font-black.text-indigo-600')).toBeVisible();
  });

  // Alternative scenario: unauthenticated user clicking Add to Cart is redirected to login
  test('unauthenticated user clicking Add to Cart from detail page is redirected to login', async ({ page }) => {
    await page.goto('/products');
    await page.waitForSelector('h3', { state: 'visible', timeout: 20000 });
    await page.locator('h3').first().click();
    await page.waitForURL(/\/product\/.+/, { timeout: 10000 });
    await page.click('button:has-text("Add to Cart")');
    await expect(page).toHaveURL(/login/, { timeout: 8000 });
  });

  // Alternative scenario: authenticated user can quick-add a product from the catalog list
  test('authenticated user can quick-add a product from the catalog list', async ({ page }) => {
    await loginAndGoToProducts(page);
    // The round + button on each product card
    const addButton = page.locator('button:has(svg path[d*="M12 4v16"])').first();
    await addButton.click();
    // Toast: "Product added to cart!"
    await expect(page.locator('text=Product added to cart!')).toBeVisible({ timeout: 10000 });
  });

});
