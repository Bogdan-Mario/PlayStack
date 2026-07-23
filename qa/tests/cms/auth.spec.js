// Run visual (demo):   npm run test:demo
// Run headless (CI):   npm test
// Interactive UI:      npm run test:ui

const { test, expect } = require('@playwright/test');

test.describe('Admin Authentication', () => {
  test('login page shows email and password fields', async ({ page }) => {
    await page.goto('/admin');
    await expect(page.locator('#email')).toBeVisible();
    await expect(page.locator('#password')).toBeVisible();
    await expect(page.getByRole('button', { name: 'Autentificare' })).toBeVisible();
  });

  test('clicking Autentificare enters the admin panel', async ({ page }) => {
    await page.goto('/admin');
    await page.waitForSelector('#email');
    await page.getByRole('button', { name: 'Autentificare' }).click();
    await expect(page.locator('text=Players List').first()).toBeVisible();
  });

  test('unauthenticated access to /admin/games redirects to login', async ({ page }) => {
    await page.goto('/admin/games');
    await expect(page).toHaveURL('/admin');
    await expect(page.locator('#email')).toBeVisible();
  });

  test('unauthenticated access to /admin/items redirects to login', async ({ page }) => {
    await page.goto('/admin/items');
    await expect(page).toHaveURL('/admin');
    await expect(page.locator('#email')).toBeVisible();
  });
});
