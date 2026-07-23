// @ts-check
const { defineConfig, devices } = require('@playwright/test');

const CMS_URL = process.env.CMS_URL || 'http://localhost:5173';

module.exports = defineConfig({
  testDir: './cms',
  timeout: 30_000,
  expect: { timeout: 5_000 },
  // Tests use independent browser contexts (fresh login each time), so they're
  // safe to run concurrently — let workers pick up tests within the same file too.
  fullyParallel: true,
  workers: process.env.CI ? 4 : undefined,
  reporter: [
    ['list'],
    ['html', { open: 'never', outputFolder: 'playwright-report' }],
  ],

  // Auto-start the CMS before tests and shut it down after.
  // In CI: always starts a fresh dev server.
  // Locally: reuses an already-running server if one is up on port 5173.
  webServer: {
    command: 'npm run dev',
    cwd: '../../src/cms/admin-panel',
    port: 5173,
    timeout: 60_000,
    reuseExistingServer: !process.env.CI,
  },

  use: {
    baseURL: CMS_URL,
    screenshot: 'only-on-failure',
    video: 'retain-on-failure',
    trace: 'retain-on-failure',
  },

  projects: [
    // Default: headless (for CI)
    {
      name: 'chromium',
      use: { ...devices['Desktop Chrome'] },
    },

    // Demo mode: headed + slow motion so the audience can follow along
    {
      name: 'demo',
      use: {
        ...devices['Desktop Chrome'],
        headless: false,
        launchOptions: {
          slowMo: Number(process.env.SLOWMO) || 600, // ms between each action — override with SLOWMO=2000
        },
        viewport: { width: 1280, height: 800 },
      },
    },
  ],
});
