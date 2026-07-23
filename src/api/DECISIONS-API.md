# DECISIONS-API.md

Architectural and contract decisions for **Task 1 — API: Players, Games & Progression**.
This document is the source of truth for the rest of the team (CMS, QA, Platform).
The machine-readable contract lives in [`openapi.yaml`](./openapi.yaml).

Status of this iteration: **Players & Authentication, Games, Gifts and
Leaderboard are all implemented.**

---

## 1. API style & conventions

- **REST over HTTP, JSON only** (`application/json`).
- **Base path / versioning:** all endpoints are served under `/v1`
  (Spring `server.servlet.context-path=/v1`). E.g. `POST /v1/auth/login`.
- **Naming:** plural resource nouns (`/players`, `/games`, `/gifts`), `camelCase`
  JSON fields.
- **Status codes:** `200` OK, `201` Created, `204` No Content, `400` validation,
  `401` missing/invalid token or bad credentials, `403` forbidden, `404` not found,
  `409` conflict.

## 2. Authentication strategy

- **Stateless JWT** (no server-side sessions; `SessionCreationPolicy.STATELESS`).
- **Algorithm:** HMAC-SHA256 (`HS256`) via the Auth0 `java-jwt` library already in `pom.xml`.
- **Token contents:** `sub` = username, custom claim `pid` = player id, `iat`, `exp`.
- **Transport:** `Authorization: Bearer <token>` header.
- **Lifetime:** `app.jwt.expiration-ms` (default **3600000 ms = 1h**), reported to
  clients via `AuthResponse.expiresIn` (seconds).
- **Secret:** `app.jwt.secret`, sourced from env var `JWT_SECRET` in production.
- **Passwords:** hashed with **BCrypt** (`BCryptPasswordEncoder`); plaintext is never stored.
- **Register auto-logs-in:** `POST /auth/register` returns a token, like `/auth/login`.
- **Public routes:** `/health/**` and `/auth/**`. Every other route requires a valid token.
- **401 shape:** a JSON `Error` body is returned by a custom `AuthenticationEntryPoint`
  (not a redirect / default HTML).

## 3. Data model decisions

- **IDs are `UUID`** (`GenerationType.UUID`) across all entities, exposed as
  `string/uuid` in the contract everywhere (revised from an earlier `Long`/`int64`
  decision after QA flagged it — UUIDs avoid sequential/guessable identifiers and
  match the original spec QA was testing against).
- **Email is required at registration** (unique, validated `@Email`), alongside
  username + password (revised from an earlier "no email" decision after QA flagged
  it). Login still uses **username + password**, not email.
- **Progress = `xp`** (`long`, starts at `0`) on `Player`. Readable via the profile;
  update endpoints will come with the progression task.
- **Username:** unique, length 3–32. **Password:** length 8–128 (validated at the DTO).

## 4. Error model

All errors share the `Error` schema:

```json
{ "code": "VALIDATION_ERROR", "message": "human readable", "details": [ { "field": "...", "issue": "..." } ] }
```

Stable `code` values currently emitted:

| code                | HTTP | When                                            |
|---------------------|------|-------------------------------------------------|
| `VALIDATION_ERROR`  | 400  | Invalid request input: body bean-validation failure, out-of-range/typed query or path param (e.g. `limit`/`pageSize` bounds, malformed UUID), or missing/malformed JSON body |
| `UNAUTHORIZED`      | 401  | Missing/invalid/expired token on a protected route |
| `INVALID_CREDENTIALS` | 401 | Wrong username/password at **login** (a genuine authentication failure) |
| `INCORRECT_PASSWORD` | 400 | Wrong `currentPassword` on `PATCH /players/me/password` (caller is already authenticated, so this is a bad-input 400, not a 401) |
| `USERNAME_TAKEN`    | 409  | Register with an existing username              |
| `EMAIL_TAKEN`       | 409  | Register with an existing email                 |
| `PLAYER_NOT_FOUND`  | 404  | Profile lookup for an unknown player            |
| `ITEM_NOT_FOUND`    | 404  | Acquiring an item that does not exist           |
| `GAME_NAME_TAKEN`   | 409  | Creating a game with a name that already exists |
| `FORBIDDEN`         | 403  | Authenticated but missing the required role (non-`DEVELOPER` on `POST /games`, non-`ADMIN` on `DELETE /players/{id}`), or acting on another player's resource (someone else's gift/profile/coins) |
| `CANNOT_GIFT_SELF`  | 400  | Sending a gift to yourself                      |
| `INSUFFICIENT_ITEM_QUANTITY` | 400 | Sending a gift for an item you don't own (enough of) |
| `RECEIVER_NOT_FOUND` | 404 | Sending a gift to an unknown player id          |
| `GIFT_NOT_FOUND`    | 404  | Accepting an unknown gift id                    |
| `GIFT_ALREADY_ACCEPTED` | 409 | Accepting a gift that's already ACCEPTED    |
| `ITEM_ID_REQUIRED`  | 400  | `POST /gifts/send` with `type=ITEM` and no `itemId` (the only supported `type`) |
| `GAME_NOT_FOUND`    | 404  | `gameId` on `POST /players/me/progress`, `GET /leaderboard`, or `PUT /leaderboard/{gameId}/score` doesn't match an existing game |
| `INVALID_PERIOD`    | 400  | `period` on `GET /leaderboard` is not one of `daily`, `weekly`, `monthly`, `all-time` |
| `INVALID_ROLE`      | 400  | `role` on `PATCH /players/{id}/role` is not one of `PLAYER`, `DEVELOPER`, `ADMIN` |

**`GlobalExceptionHandler` covers four input-validation failure modes**, all mapped to
`400 VALIDATION_ERROR` with the standard `Error` body (previously only the first was
handled — the rest leaked through as inconsistent responses):
- `MethodArgumentNotValidException` — `@Valid @RequestBody` bean-validation.
- `ConstraintViolationException` — method-level `@Validated` `@Min`/`@Max` on query/path
  params (e.g. `GET /leaderboard?limit=0`, `GET /games?pageSize=101`). **This previously
  returned `500`** — the exception was unhandled and propagated as a servlet error.
- `MethodArgumentTypeMismatchException` — a path/query param of the wrong type (e.g. a
  malformed UUID like `/players/not-a-uuid/profile`, or `?limit=abc`). Spring's default
  turned this into a `400` with an **empty body**; now it returns a proper `Error`.
- `HttpMessageNotReadableException` — missing or malformed JSON request body. Also was a
  bodiless `400` by default; now a proper `Error`.

**Status-code precedence (audited across every endpoint).** Failures are reported in this
order, because that's the order the layers run:
1. **401** — missing/invalid token. Spring Security's filter chain runs first, so an
   unauthenticated request to *any* protected route is `401` regardless of body/resource
   validity (`RestAuthenticationEntryPoint`).
2. **403** — authenticated but wrong role / not the owner. Role gating happens in the
   filter chain (before the controller), so a wrong-role caller gets `403` even with an
   invalid body — validation feedback is intentionally not leaked to callers who can't
   use the endpoint (`RestAccessDeniedHandler`).
3. **400** — request reaches the controller and fails bean-/param-validation.
4. **404 / 409 / business 400** — the service runs and hits a domain rule.

Two deliberate choices worth calling out:
- **Wrong current password on `PATCH /players/me/password` is `400 INCORRECT_PASSWORD`,
  not `401`.** The caller holds a valid token (they're authenticated); only the
  `currentPassword` body field is wrong. A `401` would wrongly imply the token/session is
  invalid and push clients to log the user out. `INVALID_CREDENTIALS` (`401`) is reserved
  for `POST /auth/login`, which is a true authentication step.
- **Ownership endpoints check existence before ownership** (`PATCH /players/{id}/profile`,
  `POST /players/{id}/coins`): an unknown id returns `404 PLAYER_NOT_FOUND`, someone
  else's id returns `403 FORBIDDEN`. This lets a caller distinguish "doesn't exist" from
  "not yours" (a minor, accepted enumeration trade-off) and keeps the codes semantically
  honest. The gift-accept flow follows the same order: existence (`404 GIFT_NOT_FOUND`) →
  ownership (`403`) → state (`409 GIFT_ALREADY_ACCEPTED`).

## 5. Player Profile & Progress decisions

- **Profile fields:** added `displayName` and `avatarUrl` (both optional, nullable) to
  `Player`. Updatable via `PATCH /players/me` (only non-null fields are applied).
- **Username is immutable** via the API: it is the JWT subject, so changing it would
  invalidate live tokens. (A dedicated rename flow can be added later if needed.)
- **Progress accumulates:** `POST /players/me/progress {amount}` adds positive XP to the
  current total (it does not overwrite). Returns the updated profile.
- **Level is derived, not stored:** `level = xp / 1000 + 1` (see `Progression`). Kept
  computed so it can never drift from `xp`.
- **Inventory model:** `InventoryItem` links `Player` ↔ `Item` with a `quantity`, unique
  on `(player_id, item_id)` so each item stacks instead of duplicating rows.
- **Acquiring items:** `POST /players/me/inventory {itemId, quantity?}` adds/stacks an item
  (interim manual hook). `InventoryService.addItem(...)` is the shared entry point the
  **gifts/rewards** task will reuse to grant items.
- **`PATCH /players/{id}/profile` added**, mirroring `PATCH /players/me` but addressed
  by id. The caller must be the player identified by `id` (compared by username from
  the JWT against the looked-up player) — updating someone else's profile returns
  `403 FORBIDDEN`, an unknown id returns `404 PLAYER_NOT_FOUND`. This was reported as
  "PATCH /players/{id}/profile returns 401" and initially suspected to be a missing
  Spring Security route pattern — `SecurityConfig` already uses `anyRequest().authenticated()`
  as a catch-all (no allowlist of paths to miss), so that wasn't the actual cause. The
  real bug was that **the endpoint simply didn't exist**: only `GET /players/{id}/profile`
  and `PATCH /players/me` were mapped, so a PATCH to `/players/{id}/profile` never
  reached a matching handler. The 401 was almost certainly a misread/mislabeled
  client-side error (e.g. a 404/405 from the missing mapping, or a stale token) rather
  than evidence of a security-filter gap — there is no path the global filter chain
  skips.

## 6. Endpoints implemented

| Method | Path                      | Auth | Purpose                                  |
|--------|---------------------------|------|------------------------------------------|
| POST   | `/auth/register`          | no   | Create account, return JWT               |
| POST   | `/auth/login`             | no   | Authenticate, return JWT                 |
| GET    | `/players/me`             | yes  | Own profile (id, username, displayName, avatarUrl, xp, level) |
| PATCH  | `/players/me`             | yes  | Update own profile (displayName, avatarUrl) |
| POST   | `/players/me/progress`    | yes  | Accumulate XP                            |
| GET    | `/players/me/inventory`   | yes  | List own item inventory                  |
| POST   | `/players/me/inventory`   | yes  | Acquire/stack an item                    |
| GET    | `/players/{id}/profile`   | yes  | Another player's public profile          |
| PATCH  | `/players/{id}/profile`   | yes (self only) | Update own profile, addressed by id |
| PATCH  | `/players/{id}/role`      | yes (ADMIN role) | Change a player's role (e.g. promote to DEVELOPER) |
| DELETE | `/players/{id}`           | yes (ADMIN role) | Delete a player account (hard delete + cascade) |
| PATCH  | `/players/me/password`    | yes  | Change own password                      |
| GET    | `/games`                  | yes  | Paginated list of games                  |
| POST   | `/games`                  | yes (DEVELOPER role) | Create a game            |
| POST   | `/items`                  | yes (ADMIN role) | Create a game item           |
| POST   | `/gifts/send`             | yes  | Send an owned item as a gift             |
| GET    | `/gifts/sent`             | yes  | List gifts sent by the caller            |
| GET    | `/gifts/received`         | yes  | List gifts received by the caller        |
| POST   | `/gifts/{id}/accept`      | yes  | Accept a received gift (SENT -> ACCEPTED) |

## 5b. Games decisions

- **`GET /games` implemented**: paginated list (`page`, `pageSize`, defaults 1/20, max
  pageSize 100), backed directly by `GameRepository` (Spring Data `Page`). Requires
  auth like every other non-`/auth` route.
- **`POST /games` implemented (developer only)**: creates a game (`name` unique,
  `activeVersion` optional). Requires the caller's JWT to carry `role: DEVELOPER`.
- **Three separate roles, no hierarchy**: `Player.role` is one of `PLAYER` (default),
  `DEVELOPER`, or `ADMIN`, embedded as a `role` claim in the JWT and mapped to a Spring
  Security `ROLE_*` authority by `JwtAuthenticationFilter`. The roles are **disjoint** —
  there is intentionally no inheritance/superuser:
  - `PLAYER` — ordinary gameplay (unchanged).
  - `DEVELOPER` — can create games (`POST /games`). This is the capability that used to
    belong to `ADMIN`.
  - `ADMIN` — platform administration: deleting an account (`DELETE /players/{id}`),
    changing a player's role (`PATCH /players/{id}/role`), and creating items
    (`POST /items`). An `ADMIN` **cannot** create games and a `DEVELOPER` **cannot** do
    any of the ADMIN actions; each gets `403 FORBIDDEN` on the other's endpoint.
  - `SecurityConfig` restricts `POST /games` to `hasRole("DEVELOPER")`, and
    `POST /items` + `PATCH /players/*/role` + `DELETE /players/*` to `hasRole("ADMIN")`
    (the `/players/*/role` and `/players/*` matchers are ordered **before** the broad
    `/players/**` `authenticated()` rule, since the first matching rule wins); every other
    protected route still only requires `authenticated()`.
  - *Why this matters for the auth flow:* a request with a **valid token but the wrong
    role** now correctly authenticates (passes the JWT filter) and then fails
    authorization with **403** (via `RestAccessDeniedHandler`, same `Error` JSON shape),
    instead of never reaching that distinction. A **missing/invalid token** still gets
    **401** from `RestAuthenticationEntryPoint`.
- **Role provisioning via `PATCH /players/{id}/role` (ADMIN only).** An ADMIN can set any
  player's role to `PLAYER`/`DEVELOPER`/`ADMIN` (e.g. promote a player to DEVELOPER). The
  request body carries `role` as a **string** (not a JSON enum) so an unrecognised value
  yields a clean `400 INVALID_ROLE` from the service rather than a Jackson parse error
  with an inconsistent body (mirrors the `LeaderboardPeriod.fromQueryParam` pattern);
  parsing is case-insensitive. The response is a dedicated `PlayerRole` shape
  (`id`, `username`, `role`) — `role` is intentionally **not** added to the general
  `PlayerProfile`, so it isn't exposed on every public profile read. **Effect is not
  retroactive:** the role lives in the JWT `role` claim, so a change only takes effect on
  the target's next issued token (re-login) — tokens already in flight keep their old
  role until they expire. Bootstrapping the first ADMIN still requires a direct DB update
  (no self-service path to ADMIN).
- **Item creation via `POST /items` (ADMIN only).** Creates an item bound to an existing
  game (`name` + `gameId`; unknown `gameId` -> `404 GAME_NOT_FOUND`). Assigned to ADMIN
  rather than DEVELOPER per the explicit request — items are treated as a
  platform-catalog concern. `ItemController`/`ItemService` are new; the previously
  empty `ItemRepository` (items were only ever created by tests/seeder before) now backs
  a real endpoint. Returns an `Item` (`id`, `name`, `gameId`, `gameName`).
- **`DELETE /players/{id}` is a hard delete with explicit cascade cleanup.** Before
  removing the `players` row, `PlayerService.deletePlayer` deletes every row that
  references the player (gifts where they are sender *or* receiver, inventory items,
  progress events, per-game scores) via `deleteBy…` repository methods, inside one
  `@Transactional`. There is no schema-level `ON DELETE CASCADE` (adding one would need a
  schema migration that `ddl-auto=update` won't apply to existing FKs), so the cleanup is
  done in code. Unknown id -> `404 PLAYER_NOT_FOUND`. No self-deletion guard: an ADMIN
  may delete any account, including their own (kept simple; revisit if needed).
- **`role` column is nullable at the schema level** (not `NOT NULL`), even though the
  Java field always defaults to `PLAYER`. Reason: with `ddl-auto=update` against a
  non-empty Postgres table, a `NOT NULL` `ALTER TABLE ... ADD COLUMN` is rejected by
  Postgres (no default, existing rows). That failure broke *every* query touching
  `Player` — including login — since the generated `SELECT` referenced a column that
  never got added. `Player.getRole()` treats a `null` DB value as `PLAYER`, so old
  rows behave correctly without requiring another manual schema reset.
- **`activeVersion`** stays a single string field on `Game` for now; a full versions
  sub-resource is out of scope here.
- **`category` added to `Game`** (free-text `String`, nullable at the schema
  level; safe to add to an already-populated table since it's a boxed/object
  type, not a primitive — see the `role`/`coins` rule above). `GET /games`
  accepts an optional `?category=` query param that filters to an **exact**
  match via `GameRepository.findByCategory`; omitted/blank means no filter.
  `category` is included in every `Game` response (including `POST /games`)
  and is settable on create via `CreateGameRequest.category` (optional).

## 5c. Gifts decisions

- **Item transfer happens at send time**, not at accept time. `POST /gifts/send`
  removes 1 unit of the item from the sender's inventory (via
  `InventoryService.removeItem`, new) and adds 1 unit to the receiver's inventory
  (via the existing `InventoryService.addItem`), then records a `Gift` row with
  status `SENT`. This reuses the same inventory-mutation path the Profile & Progress
  task built, as planned.
  - *Rationale:* simplest mental model — the receiver already has the item once a
    gift "exists"; `accept` is an acknowledgement step, not the actual transfer.
- **`POST /gifts/{id}/accept`** flips `SENT → ACCEPTED`. Only the receiver may accept
  (`403 FORBIDDEN` otherwise); accepting twice is `409 GIFT_ALREADY_ACCEPTED`. This
  resolves the previously open "respond/accept endpoint is TBD" question.
- **Validation:** `400 CANNOT_GIFT_SELF` if `recipientId == senderId`;
  `400 INSUFFICIENT_ITEM_QUANTITY` if the sender doesn't own the item (or owns too
  little); `404 RECEIVER_NOT_FOUND` / `404 ITEM_NOT_FOUND` for unknown ids.
- **`GET /gifts/sent`** and **`GET /gifts/received`** list the authenticated player's
  gifts, newest first — added so the gift flow is actually usable end-to-end, not
  just write-only.
- **Schema-migration caution applied here too:** `Gift.sentAt` (new column on an
  already-existing `gifts` table) is added **nullable at the DB level**, with the
  value always set in the constructor. This avoids the exact failure mode hit
  earlier with `Player.role` — a `NOT NULL` column added via `ddl-auto=update` to a
  non-empty table is rejected by Postgres, which silently breaks every subsequent
  query against that entity. Old/seeded rows (if any) simply get `sentAt = null`,
  which the JSON schema tolerates (`sentAt` isn't in `Gift`'s `required` list).

### Gift types: ITEM vs COINS (added after spec review)

QA flagged that `POST /gifts/send` used `receiverId` instead of the spec's
`recipientId`, and required `itemId` even though coin-gifts are part of the
spec. Both are fixed, and coin-gifts are now fully implemented rather than
stubbed:

- **`receiverId` renamed to `recipientId`** in `SendGiftRequest` and the `Gift`
  response schema, matching the spec.
- **`SendGiftRequest.type`** (`ITEM` | `COINS`, required) selects the gift kind.
  `itemId` is required only when `type=ITEM` (`400 ITEM_ID_REQUIRED` otherwise);
  `amount` is required only when `type=COINS` (`400 AMOUNT_REQUIRED` otherwise).
  This is validated imperatively in `GiftService`, not via bean-validation
  annotations, since the requirement is cross-field.
- **`Player.coins`** (new `long` balance field) backs COINS-type gifts.
  `POST /gifts/send` with `type=COINS` checks `sender.coins >= amount`
  (`400 INSUFFICIENT_COINS` otherwise), then moves the balance at send time —
  same "transfer happens at send, not accept" rule as item gifts.
- **`Gift.item` is now optional** (nullable FK) since COINS gifts have no item;
  `Gift.type` and `Gift.amount` are new columns on the same `gifts` table.
- **Schema-migration caution applied again:** `Player.coins`, `Gift.type`, and
  `Gift.amount` are all added **nullable at the DB level** (no
  `@Column(nullable = false)`), exactly per the `Player.role` / `Gift.sentAt`
  precedent above, so `ddl-auto=update` against the populated dev/prod Postgres
  DB doesn't reject the `ALTER TABLE`. Defaults are applied at the Java level
  instead: `Gift.getType()` treats a `null` DB value as `ITEM` (all
  pre-existing gifts were, in fact, item gifts).
- **Gotcha hit and fixed: `Player.coins` must be a boxed `Long`, not a
  primitive `long`.** First pass declared it as primitive `long`, which broke
  login again the same way `role` did originally — Hibernate generates a
  `NOT NULL` DDL column for primitive-typed fields **regardless of**
  `@Column(nullable = ...)`, since a primitive can never represent `null` in
  memory. Postgres rejected the `ALTER TABLE ... ADD COLUMN coins NOT NULL` on
  the non-empty `players` table, the column was never added, and every
  generated `SELECT` (which already lists `coins`) failed with "column does
  not exist" — i.e. login broken for everyone. Fixed by making the field a
  boxed `Long` (mirrors `Gift.amount`) with `getCoins()` defaulting `null` to
  `0`. **Rule going forward: any new column on an already-populated table
  must use a boxed/object Java type, never a primitive, even if you also mark
  `@Column(nullable = true)`** — the annotation alone is not sufficient.

### Coin-gifting removed; coin balance and a grant endpoint remain (revised)

Coin-to-coin gifting (the `COINS` branch of the section above) has been
**removed entirely**. `Player.coins` stays as a
plain per-player balance — it is no longer transferable between players:

- **`GiftType` is now `ITEM`-only.** The `COINS` enum value, `Gift.amount`,
  `SendGiftRequest.amount`, and `GiftService.sendCoinGift()` are all deleted.
  `POST /gifts/send` only ever sends an inventory item; `400 AMOUNT_REQUIRED`
  and `400 INSUFFICIENT_COINS` no longer exist as response codes.
- **`Player.coins` and `GET /players/me` (`PlayerProfileResponse.coins`) are
  unaffected** — the balance field and its exposure in the profile response
  stay exactly as they were.
- **New grant endpoint: `POST /players/{id}/coins`** (`{ "amount": <positive
  long> }` -> updated `PlayerProfile`), self-only (`403 FORBIDDEN` if the
  caller isn't the target player), is the only way a player's `coins` balance
  changes now that gifting can't move it. Backed by `PlayerService.addCoinsById`.
- **Jackson enum deserialization is case-insensitive**
  (`spring.jackson.mapper.accept-case-insensitive-enums=true`), added after QA's
  client sent lowercase `"type":"item"` and got rejected before reaching
  `GiftService`. Output casing is unaffected — only inbound parsing is relaxed.
- **`QaUserSeeder` grants `QA_STARTING_COINS = 1000`** to newly seeded QA
  accounts so coin-dependent QA flows (e.g. the grant endpoint test) don't
  fail against a fresh `0` balance.

## 5d. Leaderboard decisions

- **Two ranking modes on `GET /leaderboard`, with two different scoring
  models:**
  - No `gameId` -> **global leaderboard, ranked by xp.** All-time reads
    `Player.xp` directly; with a `period` (`daily`/`weekly`/`monthly`),
    ranks by xp accumulated within that sliding window instead, via
    `ProgressEvent` (see below).
  - `gameId` present -> **per-game leaderboard, ranked by a flat stored
    score** (`PlayerGameScore.score`) — no formula, no time-based
    derivation. Unknown `gameId` -> `404 GAME_NOT_FOUND`.
- **`period` query param** (`daily` / `weekly` / `monthly` / `all-time`,
  default `all-time`) selects a **sliding window from now** (e.g. `weekly` =
  last 7 days), not a calendar period, and only applies to the **global**
  leaderboard. Invalid value -> `400 INVALID_PERIOD` (validated regardless of
  whether `gameId` is present). When `gameId` is given, `period` is ignored
  and the response always echoes back `period: "all-time"`, since the
  per-game leaderboard is a flat current value with no history to filter by.
  Both `gameId` and `period` are always echoed in the response body
  (`gameId` is `null` for the global leaderboard) so clients can confirm what
  was actually applied.
- **`ProgressEvent` event log still backs the global, period-filtered
  leaderboard only.** `ProgressEvent` (`progress_events`: `player_id`,
  `game_id` nullable, `amount`, `created_at`) remains the single source of
  truth for xp accumulated within a sliding window. `gameId` on
  `ProgressEvent`/`POST /players/me/progress` is now purely an audit/
  attribution field (which game a chunk of xp came from) — it does **not**
  feed per-game ranking; per-game ranking reads `PlayerGameScore` instead.
- **Per-game score is a flat table (`player_game_scores`: `player_id`,
  `game_id`, `score`, `updated_at`, unique on `player_id`+`game_id`), updated
  via a dedicated endpoint: `PUT /leaderboard/{gameId}/score`.** Requested
  explicitly so the game SDK has a direct way to push a score, separate from
  xp progress. Semantics:
  - **Always overwrites** — no "keep highest" or accumulation logic. Each
    call replaces the stored value outright; the first call for a given
    player/game pair creates the row.
  - **No explicit forbidden-check needed** — unlike `PATCH /players/{id}/profile`
    or `POST /players/{id}/coins`, there's no path-based player id to spoof;
    the target is always `authentication.getName()`.
  - **Brand-new table**, not a column added to `players`/`games`/
    `progress_events`, so it carries none of the `ALTER TABLE ... NOT NULL`
    migration risk documented above for `role`/`coins` — starts empty, so a
    primitive `long score` + `NOT NULL` columns are safe.
  - `ProgressEventRepository.sumByGameSince` (the old per-game xp-sum query)
    was deleted as dead code now that per-game ranking no longer reads
    `ProgressEvent` at all.
- **Rank is computed in-memory** (1-based index over the already-sorted,
  already-limited query result), not stored — ranks are inherently relative
  to the current query (global vs per-game, period, and the `limit`/page
  requested), so persisting them would just be a cache that goes stale on
  every xp/progress/score change.
- **`limit`** is bounded `[1, 100]`, default `50`, validated via
  `@Validated` + `@Min`/`@Max` on the controller param, consistent with
  `GameController.listGames`'s `pageSize` validation.

## 7. Open questions / handed to later tasks

- **Roles/authorization:** three disjoint roles exist (`PLAYER`/`DEVELOPER`/`ADMIN`).
  DEVELOPER gates `POST /games`; ADMIN gates `PATCH /players/{id}/role`,
  `DELETE /players/{id}`, and `POST /items`. Admins can now promote/demote via the API,
  but **bootstrapping the first ADMIN** still requires a direct DB update (no self-service
  path to ADMIN). Further ADMIN platform-management endpoints can be added as needed.
- **Games & Versions:** the `Game.activeVersion` is a single string today; a full
  versions sub-resource is left to the Games task.
- **Leaderboard pagination:** only a `limit` (top-N) is supported; no
  page/offset filter yet (time-period filtering is supported via `period`).

## 8. QA seed accounts

- `qa_testuser` and `qa_testuser2` are seeded automatically on startup by
  `QaUserSeeder` (a `CommandLineRunner`), so gift/leaderboard test suites always have
  two known accounts to work with. Idempotent — skips accounts that already exist.
- The same seeder also creates a game named `"QA Test Game"` (idempotent —
  skipped if a game with that name already exists), so QA has a real
  `gameId` to use against `POST /players/me/progress?gameId=...` and
  `GET /leaderboard?gameId=...`. The id is a generated UUID (not fixed across
  environments) — fetch it via `GET /games` and find the entry named
  `"QA Test Game"`, or read it from the seeder's startup log line.
- Disabled by default. Enable with `QA_SEED_ENABLED=true` and supply
  `QA_TESTUSER1_PASSWORD` / `QA_TESTUSER2_PASSWORD` (see `.env.example`).
  Passwords are never hard-coded in source.

## 9. How to verify

```bash
./mvnw test          # runs the JPA mapping test + the auth/profile integration tests
./mvnw spring-boot:run   # needs a PostgreSQL on localhost:5432 (see README)
```
