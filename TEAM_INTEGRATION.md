# TEAM_INTEGRATION.md

Answer the following question:

> "Tomorrow, a new game team wants to integrate with your platform.
> What do you give them? What does their journey from zero to the first
> published score look like, and how do you facilitate fast and easy integration?"

---

## Integration journey

Our platform acts as a unified gaming ecosystem (Single Sign-On). When a new game team wants to integrate, we provide them with our API Wrapper (Python SDK). They don't need to learn our backend architecture, manage HTTP headers, or parse raw JSONs.

Here is their journey from zero to the first published score:

0. Game provisioning (Developer portal): A team member with the DEVELOPER role registers their game once in the Developer portal and receives a unique `gameId`. This is a one-time, human, web-based step — not something a shipped game does at runtime — so it lives in the portal, not the SDK. (A game can resolve its own `gameId` at boot via `sdk.list_games()`.)

1. Setup: They drop our platform_sdk.py file into their project and install the HTTP client dependency (`requests`).

2. Initialization: In their game's boot sequence, they instantiate the SDK with their `gameId`, pointing it to our production environment.

3. Player Authentication: Players create and manage their account in the Player portal. In-game, the team builds a simple login screen; when the player enters their platform credentials, the game calls sdk.login(). The SDK automatically fetches and securely stores the JWT (Access Token) in memory.

4. Gameplay & State: As the player progresses, the game calls getters like sdk.get_player_xp(). The SDK intelligently caches this data, ensuring zero network latency during active gameplay.

5. In-Game Economy & Social: If the game supports player trading, developers can easily fetch items using sdk.get_inventory() or transfer them using sdk.send_gift() without writing complex transactional logic.

6. Publishing the Score: Upon "Game Over", the game simply calls sdk.update_player_score(8500). The SDK wraps this into an authorized HTTP request targeting the game's own leaderboard, and the score instantly appears in the rankings.

**Confidence from day one:** the SDK ships with an in-memory mock of the Platform API plus a pytest suite, so a new team can write and test their entire integration end-to-end before they ever touch the real API or get network access — and keep those tests green as a regression check once they switch to production.

## SDK

Our SDK is designed as a lightweight, zero-configuration abstraction layer over the Platform API.

### Install
Since the SDK is distributed as a local module, integration is immediate. Ensure you have the standard requests library installed:

```bash
pip install requests
```

Then, simply place `platform_sdk.py` into your source folder.

### What it covers:
- Runtime game discovery: A game resolves its own `gameId` from the catalog (`list_games`). Game provisioning itself is handled once in the Developer portal, keeping the SDK focused on the player runtime path.

- Session & Security Management: Automatically attaches Authorization: Bearer <token> headers and Content-Type to all outbound requests.

- Social Economy: Abstracts the complexity of player-to-player trading. Game teams can list inventories and send/accept gifts with single method calls.

- Intelligent Caching: API calls for player info (/players/me) are memoized. Successive calls to get name, email, or XP are read from local memory, avoiding expensive TCP overhead.

- Defensive Error Handling: Validates inputs (e.g., negative scores) before sending network requests, applies a request timeout so a stalled server never freezes the game loop, and translates standard HTTP errors into a clear exception hierarchy — `PlatformAuthError` (401), `PlatformPermissionError` (403), `PlatformResourceNotFoundError` (404), `PlatformValidationError` (400/409) — all subclasses of `PlatformSDKError`, so frontend teams can catch them precisely and display UI warnings without crashing.

---

## What I learned

Collaborating with people I had just met felt like one of the biggest challenges of this hackathon, but I believe we successfully overcame this barrier. We were open to communicating and listening to everyone's opinions, which allowed the coding process to flow naturally. For me, it was crucial to fully understand my tasks first, so I could effectively discuss them with my teammates, an approach we all unanimously agreed upon.

Whenever I got stuck, the clear explanations from my teammates were incredibly helpful. There were brief moments when I felt like I was losing the logical thread of the project, but short discussions with the others put me right back on track so I could return to my work. Additionally, the mentoring team made a substantial contribution. They were always there to explain the finer details and shape our way of thinking and visualizing the solution.

We didn't really have moments of disagreement because we made all our decisions by mutual agreement, thoroughly debating the necessary details. This way, everyone was able to express their point of view, and we reached an outcome that satisfied us all.

Until now, I hadn't had the chance to see how a product goes through all these lifecycle stages: development, testing, and release. It was my first time being involved in such a comprehensive project, and I am very proud to have had this opportunity.