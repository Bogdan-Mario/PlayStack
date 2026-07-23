# QA Progress

## Status: Mock phase complete — Real phase pending API

---

## What's done

### Test suite structure
```
qa/tests/
├── conftest.py               — shared fixtures (client, auth tokens, player IDs)
├── requirements.txt          — pytest, httpx, respx, python-dotenv, pytest-html
├── playwright.config.js      — CMS test runner config (auto-starts the CMS dev server)
├── api/
│   ├── mock/                 — 36 tests, all passing, no server needed
│   │   ├── test_auth.py
│   │   ├── test_players.py
│   │   ├── test_games.py
│   │   ├── test_gifts.py
│   │   └── test_leaderboard.py
│   └── real/                 — same tests without mocks, ready for live API
│       ├── test_auth.py
│       ├── test_players.py
│       ├── test_games.py
│       ├── test_gifts.py
│       └── test_leaderboard.py
└── cms/                      — Playwright UI tests, 19 tests, no hardcoded data
    ├── helpers.js            — login + navigation helpers shared across spec files
    ├── auth.spec.js
    ├── players.spec.js
    ├── games.spec.js
    └── items.spec.js
```

### Mock phase results
```
pytest qa/tests/api/mock/ -v
36 passed in 0.09s
```

All 5 endpoint groups covered:

| File | Tests | What's covered |
|---|---|---|
| test_auth.py | 10 | login, register, token enforcement |
| test_players.py | 8 | get/patch profile, auth, 403, 404 |
| test_games.py | 5 | list, pagination shape, category filter, admin-only 403 |
| test_gifts.py | 7 | send coins/item, auth, recipient not found, amount validation, 422 |
| test_leaderboard.py | 6 | get, entry shape, no token, period/limit/gameId filters |

---

## What's pending

### Needs API to be live
- Run `qa/tests/api/real/` against the live server
- Seed `qa_testuser` / `qa_testuser2` accounts (API engineer)
- Set `TEST_GAME_ID` in `.env` once a game is seeded

### Needs spec update (not yet in openapi.yaml)
- `POST /scores` — score submission endpoint (blocks leaderboard live tests)
- Gift accept/claim endpoints (blocks full gift lifecycle tests)

### Run commands
```bash
# Mock phase — no server needed, always green
pytest qa/tests/api/mock/ -v

# Real phase — requires live API at BASE_URL
pytest qa/tests/api/real/ -v
```

---

## Findings from first live probe (partial)

API was reachable at ngrok URL. Real phase tests partially ran and surfaced 3 API bugs:

| Test | Expected | Got | Conclusion |
|---|---|---|---|
| login with `qa_testuser` | 200 | 401 | Seed accounts not created yet |
| register duplicate username | 409 | 201 | API not enforcing username uniqueness |
| register without email | 400 | 201 | API not validating required email field |

8 out of 11 auth tests passed on first run.

---

## How to switch from mock to real

When the API is live and seed accounts exist:
1. Point `BASE_URL` in `.env` to the live server
2. Run `pytest qa/tests/api/real/ -v`
3. All tests should be green — failures indicate API bugs
