const { test, expect } = require('@playwright/test');
const { loginAsAdmin, goToItems, itemsTable, leaderboardTable } = require('./helpers');

test.describe('Items, Gifts & Leaderboard', () => {
  test.beforeEach(async ({ page }) => {
    await loginAsAdmin(page);
    await goToItems(page);
  });

  test('sidebar navigates to items page', async ({ page }) => {
    await expect(page).toHaveURL('/admin/items');
  });

  test('item catalog shows at least one item', async ({ page }) => {
    await expect(itemsTable(page).locator('tbody tr').first()).toBeVisible();
  });

  test('every item in the catalog has a rarity badge', async ({ page }) => {
    const rows = itemsTable(page).locator('tbody tr');
    const count = await rows.count();
    for (let i = 0; i < count; i++) {
      const rarityCell = rows.nth(i).locator('td').nth(2);
      await expect(rarityCell).toHaveText(/Legendary|Epic|Rare|Common/i);
    }
  });

  test('Send Gift form has all required fields', async ({ page }) => {
    await expect(page.locator('text=Send a gift')).toBeVisible();
    await expect(page.locator('input[placeholder="Search player..."]')).toBeVisible();
    await expect(page.locator('input[placeholder="Select item..."]')).toBeVisible();
    await expect(page.locator('input[placeholder="1"]')).toBeVisible();
    await expect(page.getByRole('button', { name: /Send Gift/i })).toBeVisible();
  });

  test('leaderboard shows at least one player', async ({ page }) => {
    await expect(page.locator('text=Global leaderboard')).toBeVisible();
    await expect(leaderboardTable(page).locator('tbody tr').first()).toBeVisible();
  });

  test('top leaderboard player has a name and a numeric score', async ({ page }) => {
    const topRow = leaderboardTable(page).locator('tbody tr').first();
    await expect(topRow.locator('td').nth(1)).not.toBeEmpty();
    await expect(topRow.locator('td').nth(2)).toHaveText(/[\d,]+/);
  });
});
