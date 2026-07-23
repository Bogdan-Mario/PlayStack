const { test, expect } = require('@playwright/test');
const { loginAsAdmin } = require('./helpers');

test.describe('Player Management', () => {
  test.beforeEach(async ({ page }) => {
    await loginAsAdmin(page);
  });

  test('players list shows at least one player', async ({ page }) => {
    await expect(page.locator('table tbody tr').first()).toBeVisible();
  });

  test('search by name reduces the results', async ({ page }) => {
    const rows = page.locator('table tbody tr');
    const totalBefore = await rows.count();

    // Read the actual name from the first row's name span — no hardcoding
    const firstName = await rows.first().locator('td').nth(0).locator('span').innerText();
    await page.locator('input[placeholder="Search players..."]').fill(firstName.trim());

    const totalAfter = await rows.count();
    expect(totalAfter).toBeGreaterThan(0);
    expect(totalAfter).toBeLessThanOrEqual(totalBefore);
  });

  test('search by email shows only the matching player', async ({ page }) => {
    const rows = page.locator('table tbody tr');

    // Read the actual email from the first row — no hardcoding
    const firstEmail = await rows.first().locator('td').nth(1).innerText();
    await page.locator('input[placeholder="Search players..."]').fill(firstEmail.trim());

    // An exact email search should match exactly one player
    await expect(rows).toHaveCount(1);
  });

  test('search with no match shows empty table', async ({ page }) => {
    await page.locator('input[placeholder="Search players..."]').fill('zzz_no_match_xyz_999');
    await expect(page.locator('table tbody tr')).toHaveCount(0);
  });

  test('View button navigates to that player profile page', async ({ page }) => {
    await page.locator('table tbody tr').first().getByRole('button', { name: 'View' }).click();
    // Match any player ID — not a hardcoded one
    await expect(page).toHaveURL(/\/admin\/profile\/.+/);
  });

  test('every player row shows a valid status badge', async ({ page }) => {
    const rows = page.locator('table tbody tr');
    const count = await rows.count();
    for (let i = 0; i < count; i++) {
      const statusCell = rows.nth(i).locator('td').nth(3);
      await expect(statusCell).toHaveText(/active|inactive|banned/i);
    }
  });

  test('Delete user removes exactly one player from the list', async ({ page }) => {
    const rows = page.locator('table tbody tr');
    const countBefore = await rows.count();
    await rows.first().getByRole('button', { name: 'Delete user' }).click();
    await expect(rows).toHaveCount(countBefore - 1);
  });
});
