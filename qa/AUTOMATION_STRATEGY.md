# Automation Strategy

## Priority features to test

- **Auth** — login/register are the entry point to everything else; a broken token means every other endpoint fails too.
- **Players (profile)** — core data every other feature reads or mutates (coins, level, status).
- **Gifts** — the only feature that touches two players' balances at once, so it has the most ways to go wrong (insufficient balance, recipient not found, wrong amount).
- **Leaderboard** — read-heavy, filter-heavy (period/limit/gameId), and the most likely place for a silent data bug to show up first.
- **CMS admin panel** — the only place a human (admin) directly mutates production-shaped data; a UI regression there is invisible to the API test suite, so it gets its own browser-level coverage.

Games/items got lighter coverage — they're mostly static reference data with fewer state transitions.

## Test types

- **Mock API tests (pytest + respx)** — exercise the API contract (`openapi.yaml`) without a running server. Used first because the backend wasn't live yet; let us write and validate test logic in parallel with development instead of blocking on it.
- **Real API tests (pytest, same test shape, no mocks)** — the same scenarios re-run against the live server once it existed, to catch drift between the spec and the actual implementation.
- **CMS UI tests (Playwright)** — browser-level tests against the admin panel, since that's a separate codebase the API suite can't see. Every assertion reads live data from the page instead of hardcoding expected values (player names, counts, IDs) — the suite checks structure and behavior ("search narrows the result set", "every row has a valid status badge") so it doesn't break the moment seed data changes.

## Tools

- **pytest** — test runner for the API suite.
- **respx** — mocks `httpx` calls so the mock-phase tests don't need a live server.
- **httpx** — HTTP client used by the fixtures/tests.
- **pytest-xdist** — parallel test execution (`-n auto`) to keep CI fast.
- **pytest-html** — self-contained HTML reports, uploaded as CI artifacts.
- **python-dotenv** — loads `BASE_URL`/credentials from `.env` for local runs.
- **Playwright** — drives a real Chromium browser against the CMS for UI tests; headless in CI, headed + slowed down (`slowMo`) for live demos.
- **GitHub Actions** — runs everything automatically: mock tests on every push/PR, CMS tests on every push, real API tests on a nightly schedule or manual trigger (since they need a live, reachable API), and a job that comments results back on the PR.

## How tests are run

```bash
# from qa/tests/

# API — mock phase (no server needed, always green)
pytest api/mock/ -v

# API — real phase (needs a live API at BASE_URL)
pytest api/real/ -v

# CMS — headless (same as CI)
npm test

# CMS — visual, for demos (headed + slowed down)
npm run test:demo
```

CI (`.github/workflows/qa.yml`) runs the mock and CMS suites on every push/PR, the real-API suite nightly or via manual trigger, and posts a pass/fail summary as a PR comment.

## Test evolution

1. **Mock phase first.** The API wasn't live yet, so every endpoint in `openapi.yaml` got a respx-mocked test — covering success, auth failures, validation errors, and permission checks (403/404/422) without needing a server.
2. **Real phase mirrors mock phase.** Once the API was live, the same test scenarios were re-run against it (`api/real/`) with mocks removed. This surfaced real bugs immediately: duplicate usernames not rejected (409 expected, got 201), missing email not validated (400 expected, got 201), and seed accounts not yet created.
3. **Mock and real test runs collided.** After adding `.env` for the real API's URL, the mock suite started silently picking up that same `BASE_URL` and failing locally (its respx mocks are pinned to `localhost:8080`, not the live URL). Fixed by giving `api/mock/` its own `conftest.py` that pins the `client` fixture to `localhost:8080` regardless of `.env` — mock tests now run identically whether or not a real API URL is configured.
4. **CMS tests went through three iterations.** First pass guessed selectors/routes without reading the actual CMS source — wrong almost everywhere. Second pass, written against the real `LoginPage.jsx`/`App.jsx`, still failed because admin auth lives only in React state (`useState`, no cookies/localStorage) — navigating with `page.goto()` reloads the page and silently logs the test out. Fixed by clicking sidebar buttons instead. Third pass removed every hardcoded value (player names, counts, IDs) in favor of reading the actual data from the page and asserting on structure, so the suite still passes if the seed data changes — caught when reviewing whether a "top leaderboard player" test would survive someone else taking that spot.
5. **Selector robustness.** A CI-only failure (`table.first()` resolving to the wrong table) was traced to positional locators breaking under different render order. Replaced with content-based locators (matching a table by its unique header text) so identity doesn't depend on DOM position.

---

## What I learned

1. How to actively work in a team project, pushing to branches and having discussions/conflicts of interests that we fixed along the way.
2. Writing mock tests before having real situations I had to test.
3. Working to solve real problems/bugs that appeared after I ran my tests, ensuring we have a working build on the day of the presentation.
4. Automating QA tests, ensuring that nothing gets pushed before it is tested.
   
