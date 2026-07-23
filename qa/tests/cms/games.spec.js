const { test, expect } = require('@playwright/test');
const { loginAsAdmin, goToGames } = require('./helpers');

test.describe('Game Management', () => {
  test.beforeEach(async ({ page }) => {
    await loginAsAdmin(page);
    await goToGames(page);
  });

  test('sidebar navigates to games page', async ({ page }) => {
    await expect(page).toHaveURL('/admin/games');
  });

  test('games page shows at least one game', async ({ page }) => {
    await expect(page.locator('table tbody tr').first()).toBeVisible();
  });
});
