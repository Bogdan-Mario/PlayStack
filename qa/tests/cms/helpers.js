// Shared helpers for CMS Playwright tests.
//
// Auth: pure React state — no password validation, any click on "Autentificare" works.
// Navigation: MUST use sidebar buttons, NOT page.goto() for authenticated routes.
//   page.goto() reloads the page → React state resets → session lost.
//
// Sidebar nav labels (from styles.jsx navItems):
//   "Players & Auth"   → /admin
//   "Games & Versions" → /admin/games
//   "Items & Gifts"    → /admin/items  (also contains leaderboard)

const { expect } = require('@playwright/test');

async function loginAsAdmin(page) {
  await page.goto('/admin');
  await page.waitForSelector('#email');
  await page.getByRole('button', { name: 'Autentificare' }).click();
  await expect(page.locator('text=Players List').first()).toBeVisible();
}

async function goToGames(page) {
  await page.getByRole('button', { name: 'Games & Versions' }).click();
  await expect(page).toHaveURL('/admin/games');
}

async function goToItems(page) {
  await page.getByRole('button', { name: 'Items & Gifts' }).click();
  await expect(page).toHaveURL('/admin/items');
}

// Locate tables by a header unique to them, not by DOM position.
// table.first()/table.last() are fragile — they break if page layout
// or render order ever shifts. A column header is a stable identity.
function itemsTable(page) {
  return page.locator('table').filter({ has: page.locator('th', { hasText: 'Rarity' }) });
}

function leaderboardTable(page) {
  return page.locator('table').filter({ has: page.locator('th', { hasText: 'Wins' }) });
}

module.exports = { loginAsAdmin, goToGames, goToItems, itemsTable, leaderboardTable };
