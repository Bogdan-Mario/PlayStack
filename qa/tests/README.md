# QA

Test suite for the gaming platform: API (pytest) + CMS (Playwright).

```
qa/
├── AUTOMATION_STRATEGY.md — required deliverable: testing approach & rationale
├── examples/              — sample tests provided by the hackathon organizers
└── tests/                 — everything else lives here
    ├── conftest.py          — shared pytest fixtures (client, auth tokens, player IDs)
    ├── requirements.txt     — Python deps
    ├── package.json         — Node deps (Playwright)
    ├── playwright.config.js — CMS test runner config (auto-starts the CMS dev server)
    ├── .env                 — local BASE_URL override (gitignored)
    ├── QA_PROGRESS.md       — running log of test results and findings
    ├── api/
    │   ├── mock/            — pytest, no server needed, always green
    │   └── real/            — pytest against a live API (needs BASE_URL + seed accounts)
    └── cms/                 — Playwright, drives the admin panel in a real browser
```

## Run everything

All commands below run from `qa/tests/`.

```bash
# API — mock phase (no server needed)
pytest api/mock/ -v

# API — real phase (needs a live API at BASE_URL, see .env)
pytest api/real/ -v

# CMS — headless (CI)
npm test

# CMS — visual, for demos
npm run test:demo

# CMS — interactive UI mode
npm run test:ui
```

CI runs all of these automatically on push/PR via `.github/workflows/qa.yml`, plus a nightly real-API run and on-demand manual trigger.
