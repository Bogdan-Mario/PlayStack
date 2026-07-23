# QA Base Tests — Implementation Guide
## Builders Lab Hackathon 2026 — [Platform Name]

**Based on:** `openapi.yaml` v1.0.0  
**Stack:** Python · pytest · httpx · respx  
**Base URL (local):** `http://localhost:8080/v1`

> This file contains the complete test code for all confirmed endpoints in the
> spec. Mock-phase versions use `@respx.mock`. Real-phase versions are the same
> code without the decorator. Copy each file into `qa/tests/api/`.

---

## Files to Create

```
qa/
├── conftest.py
└── tests/
    └── api/
        ├── test_auth.py
        ├── test_players.py
        ├── test_games.py
        ├── test_gifts.py
        └── test_leaderboard.py
```

---

## conftest.py

```python
"""
Shared fixtures for all QA tests.
All field names match openapi.yaml v1.0.0 exactly.

Token field:     accessToken   (camelCase — NOT access_token)
Auth header:     Authorization: Bearer <accessToken>
Player ID:       UUID string
Base URL:        http://localhost:8080/v1
"""

import pytest
import httpx
from dotenv import load_dotenv
import os

load_dotenv()

BASE_URL   = os.getenv("BASE_URL",      "http://localhost:8080/v1")
TEST_USER  = os.getenv("TEST_USER",     "qa_testuser")
TEST_PASS  = os.getenv("TEST_PASS",     "Qapassword1!")
TEST_USER2 = os.getenv("TEST_USER_2",   "qa_testuser2")
TEST_PASS2 = os.getenv("TEST_PASS_2",   "Qapassword2!")
TEST_GAME_ID = os.getenv("TEST_GAME_ID", "")  # fill after seed game is created


# ---------------------------------------------------------------------------
# HTTP clients
# ---------------------------------------------------------------------------

@pytest.fixture(scope="session")
def client():
    """Unauthenticated client. Use for public endpoints and auth tests."""
    with httpx.Client(base_url=BASE_URL, timeout=10.0) as c:
        yield c


# ---------------------------------------------------------------------------
# Auth tokens — session-scoped so login happens once per test run
# ---------------------------------------------------------------------------

@pytest.fixture(scope="session")
def auth_token(client):
    """
    JWT for player 1. Field name is `accessToken` per spec AuthResponse schema.
    """
    r = client.post("/auth/login", json={
        "username": TEST_USER,
        "password": TEST_PASS
    })
    assert r.status_code == 200, f"Login failed for {TEST_USER}: {r.status_code} {r.text}"
    token = r.json().get("accessToken")
    assert token, f"accessToken missing from login response: {r.json()}"
    return token


@pytest.fixture(scope="session")
def auth_token_2(client):
    """JWT for player 2. Used in gift send/receive tests."""
    r = client.post("/auth/login", json={
        "username": TEST_USER2,
        "password": TEST_PASS2
    })
    assert r.status_code == 200, f"Login failed for {TEST_USER2}: {r.status_code} {r.text}"
    token = r.json().get("accessToken")
    assert token, f"accessToken missing from login response: {r.json()}"
    return token


# ---------------------------------------------------------------------------
# Player IDs — extracted from login response (AuthResponse embeds PlayerProfile)
# ---------------------------------------------------------------------------

@pytest.fixture(scope="session")
def player_id(client):
    """UUID of player 1. Extracted from AuthResponse.player.id"""
    r = client.post("/auth/login", json={
        "username": TEST_USER,
        "password": TEST_PASS
    })
    assert r.status_code == 200
    player_id = r.json().get("player", {}).get("id")
    assert player_id, "player.id missing from login response"
    return player_id


@pytest.fixture(scope="session")
def player_id_2(client):
    """UUID of player 2. Used as recipientId in gift tests."""
    r = client.post("/auth/login", json={
        "username": TEST_USER2,
        "password": TEST_PASS2
    })
    assert r.status_code == 200
    pid = r.json().get("player", {}).get("id")
    assert pid, "player.id missing from login response for player 2"
    return pid


# ---------------------------------------------------------------------------
# Authenticated clients
# ---------------------------------------------------------------------------

@pytest.fixture
def authed_client(auth_token):
    """Authenticated client for player 1."""
    with httpx.Client(
        base_url=BASE_URL,
        headers={"Authorization": f"Bearer {auth_token}"},
        timeout=10.0
    ) as c:
        yield c


@pytest.fixture
def authed_client_2(auth_token_2):
    """Authenticated client for player 2. Used in gift tests."""
    with httpx.Client(
        base_url=BASE_URL,
        headers={"Authorization": f"Bearer {auth_token_2}"},
        timeout=10.0
    ) as c:
        yield c
```

---

## test_auth.py

```python
"""
Authentication tests.

Endpoints:
  POST /auth/register   (public)
  POST /auth/login      (public)

Auth is tested for both happy paths and every constraint defined in the spec:
  - username: 3–32 chars
  - password: 8–128 chars
  - email: valid format
  - 409 on duplicate username or email
  - 401 on wrong credentials
  - token enforcement on protected endpoint GET /players/{id}/profile
"""

import pytest
import httpx
import respx
import uuid

BASE = "http://localhost:8080/v1"

VALID_REGISTER = {
    "username": f"qa_reg_{uuid.uuid4().hex[:6]}",
    "email":    f"qa_{uuid.uuid4().hex[:6]}@test.com",
    "password": "Qapassword1!"
}


# ============================================================
# MOCK PHASE — remove @respx.mock decorator when API is live
# ============================================================

class TestLoginMock:
    @respx.mock
    def test_login_success(self, client):
        respx.post(f"{BASE}/auth/login").mock(return_value=httpx.Response(200, json={
            "accessToken": "mock-jwt-token",
            "tokenType":   "Bearer",
            "expiresIn":   3600,
            "player": {
                "id":       "123e4567-e89b-12d3-a456-426614174000",
                "username": "qa_testuser"
            }
        }))
        r = client.post("/auth/login", json={
            "username": "qa_testuser",
            "password": "Qapassword1!"
        })
        assert r.status_code == 200
        body = r.json()
        assert "accessToken"  in body
        assert body["tokenType"] == "Bearer"
        assert "player" in body
        assert "id" in body["player"]

    @respx.mock
    def test_login_wrong_password(self, client):
        respx.post(f"{BASE}/auth/login").mock(return_value=httpx.Response(401, json={
            "code":    "UNAUTHORIZED",
            "message": "Invalid credentials"
        }))
        r = client.post("/auth/login", json={
            "username": "qa_testuser",
            "password": "totallyWRONG"
        })
        assert r.status_code == 401

    @respx.mock
    def test_login_unknown_user(self, client):
        respx.post(f"{BASE}/auth/login").mock(return_value=httpx.Response(401, json={
            "code":    "UNAUTHORIZED",
            "message": "Invalid credentials"
        }))
        r = client.post("/auth/login", json={
            "username": "nobody_xyz_999",
            "password": "Qapassword1!"
        })
        assert r.status_code == 401


class TestRegisterMock:
    @respx.mock
    def test_register_success(self, client):
        respx.post(f"{BASE}/auth/register").mock(return_value=httpx.Response(201, json={
            "accessToken": "mock-jwt-token",
            "tokenType":   "Bearer",
            "expiresIn":   3600,
            "player": {
                "id":       "223e4567-e89b-12d3-a456-426614174001",
                "username": "qa_newplayer"
            }
        }))
        r = client.post("/auth/register", json={
            "username": "qa_newplayer",
            "email":    "qa_new@test.com",
            "password": "Qapassword1!"
        })
        assert r.status_code == 201
        body = r.json()
        assert "accessToken" in body
        assert "player" in body

    @respx.mock
    def test_register_duplicate_username(self, client):
        respx.post(f"{BASE}/auth/register").mock(return_value=httpx.Response(409, json={
            "code":    "CONFLICT",
            "message": "Username or email already in use"
        }))
        r = client.post("/auth/register", json={
            "username": "qa_testuser",   # already exists
            "email":    "other@test.com",
            "password": "Qapassword1!"
        })
        assert r.status_code == 409

    @respx.mock
    def test_register_missing_email(self, client):
        respx.post(f"{BASE}/auth/register").mock(return_value=httpx.Response(400, json={
            "code":    "BAD_REQUEST",
            "message": "The request payload is invalid."
        }))
        r = client.post("/auth/register", json={
            "username": "qa_noemail",
            "password": "Qapassword1!"
            # email is required — omitted intentionally
        })
        assert r.status_code == 400

    @respx.mock
    def test_register_username_too_short(self, client):
        respx.post(f"{BASE}/auth/register").mock(return_value=httpx.Response(400, json={
            "code":    "BAD_REQUEST",
            "message": "The request payload is invalid."
        }))
        r = client.post("/auth/register", json={
            "username": "ab",            # minLength is 3
            "email":    "short@test.com",
            "password": "Qapassword1!"
        })
        assert r.status_code == 400

    @respx.mock
    def test_register_password_too_short(self, client):
        respx.post(f"{BASE}/auth/register").mock(return_value=httpx.Response(400, json={
            "code":    "BAD_REQUEST",
            "message": "The request payload is invalid."
        }))
        r = client.post("/auth/register", json={
            "username": "qa_shortpass",
            "email":    "shortpass@test.com",
            "password": "abc123"         # minLength is 8
        })
        assert r.status_code == 400


class TestTokenEnforcementMock:
    @respx.mock
    def test_no_token_returns_401(self, client):
        fake_id = "123e4567-e89b-12d3-a456-426614174000"
        respx.get(f"{BASE}/players/{fake_id}/profile").mock(
            return_value=httpx.Response(401, json={
                "code": "UNAUTHORIZED", "message": "Missing or invalid authentication token"
            })
        )
        r = client.get(f"/players/{fake_id}/profile")
        assert r.status_code == 401

    @respx.mock
    def test_garbage_token_returns_401(self, client):
        fake_id = "123e4567-e89b-12d3-a456-426614174000"
        respx.get(f"{BASE}/players/{fake_id}/profile").mock(
            return_value=httpx.Response(401, json={
                "code": "UNAUTHORIZED", "message": "Missing or invalid authentication token"
            })
        )
        r = client.get(
            f"/players/{fake_id}/profile",
            headers={"Authorization": "Bearer this.is.not.valid"}
        )
        assert r.status_code == 401


# ============================================================
# REAL PHASE — remove @respx.mock, uncomment these when API is live
# ============================================================

# class TestLoginReal:
#     def test_login_success(self, client):
#         r = client.post("/auth/login", json={
#             "username": "qa_testuser",
#             "password": "Qapassword1!"
#         })
#         assert r.status_code == 200
#         body = r.json()
#         assert "accessToken"  in body
#         assert body["tokenType"] == "Bearer"
#         assert "expiresIn" in body
#         assert "player" in body
#         assert "id" in body["player"]
#         assert "username" in body["player"]
#
#     def test_login_wrong_password(self, client):
#         r = client.post("/auth/login", json={
#             "username": "qa_testuser",
#             "password": "totallyWRONG"
#         })
#         assert r.status_code == 401
#
#     def test_login_unknown_user(self, client):
#         r = client.post("/auth/login", json={
#             "username": "nobody_xyz_999",
#             "password": "Qapassword1!"
#         })
#         assert r.status_code == 401
#
#
# class TestRegisterReal:
#     def test_register_success(self, client):
#         r = client.post("/auth/register", json={
#             "username": f"qa_live_{uuid.uuid4().hex[:6]}",
#             "email":    f"qa_live_{uuid.uuid4().hex[:6]}@test.com",
#             "password": "Qapassword1!"
#         })
#         assert r.status_code == 201
#         body = r.json()
#         assert "accessToken" in body
#         assert "player" in body
#         assert "id" in body["player"]
#
#     def test_register_duplicate_username(self, client):
#         r = client.post("/auth/register", json={
#             "username": "qa_testuser",
#             "email":    "different@test.com",
#             "password": "Qapassword1!"
#         })
#         assert r.status_code == 409
#
#     def test_register_missing_email(self, client):
#         r = client.post("/auth/register", json={
#             "username": "qa_noemail",
#             "password": "Qapassword1!"
#         })
#         assert r.status_code == 400
#
#     def test_register_username_too_short(self, client):
#         r = client.post("/auth/register", json={
#             "username": "ab",
#             "email":    "short@test.com",
#             "password": "Qapassword1!"
#         })
#         assert r.status_code == 400
#
#     def test_register_password_too_short(self, client):
#         r = client.post("/auth/register", json={
#             "username": "qa_shortpass",
#             "email":    "shortpass@test.com",
#             "password": "abc123"
#         })
#         assert r.status_code == 400
#
#
# class TestTokenEnforcementReal:
#     def test_no_token_returns_401(self, client, player_id):
#         r = client.get(f"/players/{player_id}/profile")
#         assert r.status_code == 401
#
#     def test_garbage_token_returns_401(self, client, player_id):
#         r = client.get(
#             f"/players/{player_id}/profile",
#             headers={"Authorization": "Bearer this.is.not.valid"}
#         )
#         assert r.status_code == 401
#
#     def test_valid_token_grants_access(self, authed_client, player_id):
#         r = authed_client.get(f"/players/{player_id}/profile")
#         assert r.status_code == 200
```

---

## test_players.py

```python
"""
Player profile tests.

Endpoints:
  GET   /players/{id}/profile   → 200 PlayerProfile | 401 | 404
  PATCH /players/{id}/profile   → 200 PlayerProfile | 400 | 401 | 403 | 404

PlayerProfile fields (from spec):
  id, username, email, displayName, avatarUrl, level, coins, createdAt

UpdateProfileRequest fields (only these two are updatable):
  displayName (string, maxLength 64)
  avatarUrl   (string, uri format)
"""

import pytest
import httpx
import respx

BASE    = "http://localhost:8080/v1"
FAKE_ID = "123e4567-e89b-12d3-a456-426614174000"
OTHER_ID = "999e4567-e89b-12d3-a456-426614174999"

MOCK_PROFILE = {
    "id":          FAKE_ID,
    "username":    "qa_testuser",
    "email":       "qa@test.com",
    "displayName": "QA Player",
    "avatarUrl":   "https://example.com/avatar.png",
    "level":       1,
    "coins":       100,
    "createdAt":   "2026-06-16T10:00:00Z"
}


# ============================================================
# MOCK PHASE
# ============================================================

class TestGetProfileMock:
    @respx.mock
    def test_get_profile_success(self, client):
        respx.get(f"{BASE}/players/{FAKE_ID}/profile").mock(
            return_value=httpx.Response(200, json=MOCK_PROFILE)
        )
        r = client.get(
            f"/players/{FAKE_ID}/profile",
            headers={"Authorization": "Bearer mock-token"}
        )
        assert r.status_code == 200
        body = r.json()
        # Required fields from spec schema
        assert "id"       in body
        assert "username" in body

    @respx.mock
    def test_get_profile_shape(self, client):
        respx.get(f"{BASE}/players/{FAKE_ID}/profile").mock(
            return_value=httpx.Response(200, json=MOCK_PROFILE)
        )
        r = client.get(
            f"/players/{FAKE_ID}/profile",
            headers={"Authorization": "Bearer mock-token"}
        )
        body = r.json()
        assert isinstance(body["level"],  int) and body["level"]  >= 1
        assert isinstance(body["coins"],  int) and body["coins"]  >= 0

    @respx.mock
    def test_get_profile_no_token(self, client):
        respx.get(f"{BASE}/players/{FAKE_ID}/profile").mock(
            return_value=httpx.Response(401, json={
                "code": "UNAUTHORIZED", "message": "Missing or invalid authentication token"
            })
        )
        r = client.get(f"/players/{FAKE_ID}/profile")
        assert r.status_code == 401

    @respx.mock
    def test_get_profile_not_found(self, client):
        nonexistent = "00000000-0000-0000-0000-000000000000"
        respx.get(f"{BASE}/players/{nonexistent}/profile").mock(
            return_value=httpx.Response(404, json={
                "code": "NOT_FOUND", "message": "Resource not found"
            })
        )
        r = client.get(
            f"/players/{nonexistent}/profile",
            headers={"Authorization": "Bearer mock-token"}
        )
        assert r.status_code == 404


class TestPatchProfileMock:
    @respx.mock
    def test_patch_display_name(self, client):
        updated = {**MOCK_PROFILE, "displayName": "Updated Name"}
        respx.patch(f"{BASE}/players/{FAKE_ID}/profile").mock(
            return_value=httpx.Response(200, json=updated)
        )
        r = client.patch(
            f"/players/{FAKE_ID}/profile",
            json={"displayName": "Updated Name"},
            headers={"Authorization": "Bearer mock-token"}
        )
        assert r.status_code == 200
        assert r.json()["displayName"] == "Updated Name"

    @respx.mock
    def test_patch_avatar_url(self, client):
        new_url = "https://example.com/new-avatar.png"
        updated = {**MOCK_PROFILE, "avatarUrl": new_url}
        respx.patch(f"{BASE}/players/{FAKE_ID}/profile").mock(
            return_value=httpx.Response(200, json=updated)
        )
        r = client.patch(
            f"/players/{FAKE_ID}/profile",
            json={"avatarUrl": new_url},
            headers={"Authorization": "Bearer mock-token"}
        )
        assert r.status_code == 200
        assert r.json()["avatarUrl"] == new_url

    @respx.mock
    def test_patch_other_player_forbidden(self, client):
        respx.patch(f"{BASE}/players/{OTHER_ID}/profile").mock(
            return_value=httpx.Response(403, json={
                "code": "FORBIDDEN", "message": "Authenticated but not allowed to perform this action"
            })
        )
        r = client.patch(
            f"/players/{OTHER_ID}/profile",
            json={"displayName": "Hacker"},
            headers={"Authorization": "Bearer mock-token"}
        )
        assert r.status_code == 403

    @respx.mock
    def test_patch_no_token(self, client):
        respx.patch(f"{BASE}/players/{FAKE_ID}/profile").mock(
            return_value=httpx.Response(401, json={
                "code": "UNAUTHORIZED", "message": "Missing or invalid authentication token"
            })
        )
        r = client.patch(
            f"/players/{FAKE_ID}/profile",
            json={"displayName": "Ghost"}
        )
        assert r.status_code == 401


# ============================================================
# REAL PHASE
# ============================================================

# class TestGetProfileReal:
#     def test_get_own_profile(self, authed_client, player_id):
#         r = authed_client.get(f"/players/{player_id}/profile")
#         assert r.status_code == 200
#         body = r.json()
#         assert body["id"] == player_id
#         assert "username" in body
#         assert isinstance(body.get("level", 1), int)
#         assert isinstance(body.get("coins", 0), int)
#
#     def test_get_profile_no_token(self, client, player_id):
#         r = client.get(f"/players/{player_id}/profile")
#         assert r.status_code == 401
#
#     def test_get_profile_not_found(self, authed_client):
#         r = authed_client.get("/players/00000000-0000-0000-0000-000000000000/profile")
#         assert r.status_code == 404
#
#
# class TestPatchProfileReal:
#     def test_patch_display_name(self, authed_client, player_id):
#         new_name = f"QA Player {uuid.uuid4().hex[:4]}"
#         r = authed_client.patch(f"/players/{player_id}/profile", json={"displayName": new_name})
#         assert r.status_code == 200
#         assert r.json()["displayName"] == new_name
#
#     def test_patch_reflects_on_get(self, authed_client, player_id):
#         new_name = f"Verified {uuid.uuid4().hex[:4]}"
#         authed_client.patch(f"/players/{player_id}/profile", json={"displayName": new_name})
#         r = authed_client.get(f"/players/{player_id}/profile")
#         assert r.json()["displayName"] == new_name
#
#     def test_patch_other_player_forbidden(self, authed_client, player_id_2):
#         r = authed_client.patch(f"/players/{player_id_2}/profile", json={"displayName": "Hacker"})
#         assert r.status_code == 403
#
#     def test_patch_no_token(self, client, player_id):
#         r = client.patch(f"/players/{player_id}/profile", json={"displayName": "Ghost"})
#         assert r.status_code == 401
```

---

## test_games.py

```python
"""
Games catalog tests.

Endpoints:
  GET  /games   → 200 GameList | 401
  POST /games   → 201 Game | 400 | 401 | 403  (admin/CMS only)

GameList response: { items: [...], pagination: { page, pageSize, total } }
Game fields: id, name, category, description, thumbnailUrl, published, createdAt

Query params for GET /games:
  page      (integer, default 1, min 1)
  pageSize  (integer, default 20, min 1, max 100)
  category  (string, optional)
"""

import pytest
import httpx
import respx

BASE = "http://localhost:8080/v1"

MOCK_GAME = {
    "id":          "aaa00000-e89b-12d3-a456-426614174000",
    "name":        "Space Raiders",
    "description": "An arcade shooter",
    "category":    "arcade",
    "thumbnailUrl": "https://example.com/thumb.png",
    "published":   True,
    "createdAt":   "2026-06-16T10:00:00Z"
}

MOCK_GAME_LIST = {
    "items":      [MOCK_GAME],
    "pagination": {"page": 1, "pageSize": 20, "total": 1}
}


# ============================================================
# MOCK PHASE
# ============================================================

class TestListGamesMock:
    @respx.mock
    def test_list_games_success(self, client):
        respx.get(f"{BASE}/games").mock(
            return_value=httpx.Response(200, json=MOCK_GAME_LIST)
        )
        r = client.get("/games", headers={"Authorization": "Bearer mock-token"})
        assert r.status_code == 200
        body = r.json()
        assert "items"      in body
        assert "pagination" in body
        assert isinstance(body["items"], list)

    @respx.mock
    def test_list_games_pagination_shape(self, client):
        respx.get(f"{BASE}/games").mock(
            return_value=httpx.Response(200, json=MOCK_GAME_LIST)
        )
        r = client.get("/games", headers={"Authorization": "Bearer mock-token"})
        pagination = r.json()["pagination"]
        assert "page"     in pagination
        assert "pageSize" in pagination
        assert "total"    in pagination

    @respx.mock
    def test_list_games_no_token(self, client):
        respx.get(f"{BASE}/games").mock(
            return_value=httpx.Response(401, json={
                "code": "UNAUTHORIZED", "message": "Missing or invalid authentication token"
            })
        )
        r = client.get("/games")
        assert r.status_code == 401

    @respx.mock
    def test_list_games_category_filter(self, client):
        respx.get(f"{BASE}/games").mock(
            return_value=httpx.Response(200, json=MOCK_GAME_LIST)
        )
        r = client.get(
            "/games",
            params={"category": "arcade"},
            headers={"Authorization": "Bearer mock-token"}
        )
        assert r.status_code == 200
        for game in r.json()["items"]:
            assert game["category"] == "arcade"

    @respx.mock
    def test_create_game_regular_player_forbidden(self, client):
        respx.post(f"{BASE}/games").mock(
            return_value=httpx.Response(403, json={
                "code": "FORBIDDEN", "message": "Authenticated but not allowed to perform this action"
            })
        )
        r = client.post(
            "/games",
            json={"name": "Hack Game", "category": "action"},
            headers={"Authorization": "Bearer mock-regular-player-token"}
        )
        assert r.status_code == 403


# ============================================================
# REAL PHASE
# ============================================================

# class TestListGamesReal:
#     def test_list_games_success(self, authed_client):
#         r = authed_client.get("/games")
#         assert r.status_code == 200
#         body = r.json()
#         assert "items" in body
#         assert "pagination" in body
#         assert isinstance(body["items"], list)
#
#     def test_list_games_pagination_shape(self, authed_client):
#         r = authed_client.get("/games")
#         p = r.json()["pagination"]
#         assert "page" in p and "pageSize" in p and "total" in p
#
#     def test_list_games_pagesize_respected(self, authed_client):
#         r = authed_client.get("/games", params={"pageSize": 1})
#         assert r.status_code == 200
#         assert len(r.json()["items"]) <= 1
#
#     def test_list_games_category_filter(self, authed_client):
#         r = authed_client.get("/games", params={"category": "arcade"})
#         assert r.status_code == 200
#         for game in r.json()["items"]:
#             assert game["category"] == "arcade"
#
#     def test_list_games_no_token(self, client):
#         r = client.get("/games")
#         assert r.status_code == 401
#
#     def test_create_game_regular_player_forbidden(self, authed_client):
#         r = authed_client.post("/games", json={"name": "Hack Game", "category": "action"})
#         assert r.status_code == 403
```

---

## test_gifts.py

```python
"""
Gift sending tests.

Endpoint:
  POST /gifts/send → 201 Gift | 400 | 401 | 404 | 422

SendGiftRequest fields:
  recipientId  (UUID, required)
  type         (enum: coins | item, required)
  amount       (integer, min 1, required)
  itemId       (UUID, required when type is 'item')
  message      (string, maxLength 255, optional)

Gift response fields:
  id, senderId, recipientId, type, amount, itemId, message, status, sentAt
  status enum: pending | delivered | claimed

NOTE: The spec defines POST /gifts/send and the Gift schema with status enum,
but does NOT yet define accept/claim endpoints. Tests for those will be added
once the spec is updated. Tracked in AUTOMATION_STRATEGY.md section 9, item 4.
"""

import pytest
import httpx
import respx

BASE      = "http://localhost:8080/v1"
SENDER_ID = "123e4567-e89b-12d3-a456-426614174000"
RECIP_ID  = "456e4567-e89b-12d3-a456-426614174001"

MOCK_GIFT = {
    "id":          "gift-uuid-001",
    "senderId":    SENDER_ID,
    "recipientId": RECIP_ID,
    "type":        "coins",
    "amount":      50,
    "message":     "Nice match!",
    "status":      "pending",
    "sentAt":      "2026-06-16T10:00:00Z"
}


# ============================================================
# MOCK PHASE
# ============================================================

class TestSendGiftMock:
    @respx.mock
    def test_send_coins_gift(self, client):
        respx.post(f"{BASE}/gifts/send").mock(
            return_value=httpx.Response(201, json=MOCK_GIFT)
        )
        r = client.post(
            "/gifts/send",
            json={"recipientId": RECIP_ID, "type": "coins", "amount": 50, "message": "Nice match!"},
            headers={"Authorization": "Bearer mock-token"}
        )
        assert r.status_code == 201
        body = r.json()
        # Required fields from Gift schema
        assert "id"          in body
        assert "senderId"    in body
        assert "recipientId" in body
        assert "type"        in body
        assert "status"      in body

    @respx.mock
    def test_send_gift_status_is_pending(self, client):
        respx.post(f"{BASE}/gifts/send").mock(
            return_value=httpx.Response(201, json=MOCK_GIFT)
        )
        r = client.post(
            "/gifts/send",
            json={"recipientId": RECIP_ID, "type": "coins", "amount": 10},
            headers={"Authorization": "Bearer mock-token"}
        )
        assert r.json()["status"] == "pending"

    @respx.mock
    def test_send_gift_no_token(self, client):
        respx.post(f"{BASE}/gifts/send").mock(
            return_value=httpx.Response(401, json={
                "code": "UNAUTHORIZED", "message": "Missing or invalid authentication token"
            })
        )
        r = client.post(
            "/gifts/send",
            json={"recipientId": RECIP_ID, "type": "coins", "amount": 10}
        )
        assert r.status_code == 401

    @respx.mock
    def test_send_gift_recipient_not_found(self, client):
        nonexistent = "00000000-0000-0000-0000-000000000000"
        respx.post(f"{BASE}/gifts/send").mock(
            return_value=httpx.Response(404, json={
                "code": "NOT_FOUND", "message": "Recipient player not found"
            })
        )
        r = client.post(
            "/gifts/send",
            json={"recipientId": nonexistent, "type": "coins", "amount": 10},
            headers={"Authorization": "Bearer mock-token"}
        )
        assert r.status_code == 404

    @respx.mock
    def test_send_gift_amount_below_minimum(self, client):
        respx.post(f"{BASE}/gifts/send").mock(
            return_value=httpx.Response(400, json={
                "code": "BAD_REQUEST", "message": "The request payload is invalid."
            })
        )
        r = client.post(
            "/gifts/send",
            json={"recipientId": RECIP_ID, "type": "coins", "amount": 0},  # min is 1
            headers={"Authorization": "Bearer mock-token"}
        )
        assert r.status_code == 400

    @respx.mock
    def test_send_item_gift_missing_item_id(self, client):
        respx.post(f"{BASE}/gifts/send").mock(
            return_value=httpx.Response(400, json={
                "code": "BAD_REQUEST", "message": "itemId is required when type is item"
            })
        )
        r = client.post(
            "/gifts/send",
            json={"recipientId": RECIP_ID, "type": "item", "amount": 1},  # itemId missing
            headers={"Authorization": "Bearer mock-token"}
        )
        assert r.status_code == 400

    @respx.mock
    def test_send_gift_insufficient_balance(self, client):
        respx.post(f"{BASE}/gifts/send").mock(
            return_value=httpx.Response(422, json={
                "code": "UNPROCESSABLE", "message": "Insufficient balance or gift not allowed"
            })
        )
        r = client.post(
            "/gifts/send",
            json={"recipientId": RECIP_ID, "type": "coins", "amount": 999999},
            headers={"Authorization": "Bearer mock-token"}
        )
        assert r.status_code == 422


# ============================================================
# REAL PHASE
# ============================================================

# class TestSendGiftReal:
#     def test_send_coins_gift(self, authed_client, player_id, player_id_2):
#         r = authed_client.post("/gifts/send", json={
#             "recipientId": player_id_2,
#             "type":        "coins",
#             "amount":      10,
#             "message":     "test gift"
#         })
#         assert r.status_code == 201
#         body = r.json()
#         assert body["senderId"]    == player_id
#         assert body["recipientId"] == player_id_2
#         assert body["status"]      == "pending"
#         assert body["type"]        == "coins"
#         assert body["amount"]      == 10
#
#     def test_send_gift_no_token(self, client, player_id_2):
#         r = client.post("/gifts/send", json={
#             "recipientId": player_id_2, "type": "coins", "amount": 10
#         })
#         assert r.status_code == 401
#
#     def test_send_gift_recipient_not_found(self, authed_client):
#         r = authed_client.post("/gifts/send", json={
#             "recipientId": "00000000-0000-0000-0000-000000000000",
#             "type":        "coins",
#             "amount":      10
#         })
#         assert r.status_code == 404
#
#     def test_send_gift_amount_zero(self, authed_client, player_id_2):
#         r = authed_client.post("/gifts/send", json={
#             "recipientId": player_id_2, "type": "coins", "amount": 0
#         })
#         assert r.status_code == 400
#
#     def test_send_item_gift_missing_item_id(self, authed_client, player_id_2):
#         r = authed_client.post("/gifts/send", json={
#             "recipientId": player_id_2, "type": "item", "amount": 1
#         })
#         assert r.status_code == 400
```

---

## test_leaderboard.py

```python
"""
Leaderboard tests.

Endpoint:
  GET /leaderboard → 200 Leaderboard | 401

Query params:
  gameId  (UUID, optional)
  period  (enum: daily | weekly | monthly | all-time, default all-time)
  limit   (integer, default 50, min 1, max 100)

Leaderboard response:
  { gameId, period, entries: [{ rank, playerId, username, score, avatarUrl }] }

LeaderboardEntry required fields: rank, playerId, username, score

NOTE: There is no POST /scores in the current spec. Score submission endpoint
is not yet defined. Tracked in AUTOMATION_STRATEGY.md section 9, item 3.
These tests validate the GET /leaderboard endpoint only.
"""

import pytest
import httpx
import respx
import os

BASE         = "http://localhost:8080/v1"
TEST_GAME_ID = os.getenv("TEST_GAME_ID", "aaa00000-e89b-12d3-a456-426614174000")

MOCK_LEADERBOARD = {
    "gameId": TEST_GAME_ID,
    "period": "all-time",
    "entries": [
        {"rank": 1, "playerId": "pid-001", "username": "top_player",  "score": 9850},
        {"rank": 2, "playerId": "pid-002", "username": "qa_testuser", "score": 7200},
    ]
}


# ============================================================
# MOCK PHASE
# ============================================================

class TestLeaderboardMock:
    @respx.mock
    def test_get_leaderboard_success(self, client):
        respx.get(f"{BASE}/leaderboard").mock(
            return_value=httpx.Response(200, json=MOCK_LEADERBOARD)
        )
        r = client.get("/leaderboard", headers={"Authorization": "Bearer mock-token"})
        assert r.status_code == 200
        body = r.json()
        assert "entries" in body
        assert isinstance(body["entries"], list)

    @respx.mock
    def test_leaderboard_entry_shape(self, client):
        respx.get(f"{BASE}/leaderboard").mock(
            return_value=httpx.Response(200, json=MOCK_LEADERBOARD)
        )
        r = client.get("/leaderboard", headers={"Authorization": "Bearer mock-token"})
        entries = r.json()["entries"]
        assert len(entries) > 0
        entry = entries[0]
        # Required fields from LeaderboardEntry schema
        assert "rank"     in entry
        assert "playerId" in entry
        assert "username" in entry
        assert "score"    in entry
        assert isinstance(entry["rank"],  int) and entry["rank"] >= 1
        assert isinstance(entry["score"], int)

    @respx.mock
    def test_leaderboard_no_token(self, client):
        respx.get(f"{BASE}/leaderboard").mock(
            return_value=httpx.Response(401, json={
                "code": "UNAUTHORIZED", "message": "Missing or invalid authentication token"
            })
        )
        r = client.get("/leaderboard")
        assert r.status_code == 401

    @respx.mock
    def test_leaderboard_period_filter(self, client):
        weekly = {**MOCK_LEADERBOARD, "period": "weekly"}
        respx.get(f"{BASE}/leaderboard").mock(
            return_value=httpx.Response(200, json=weekly)
        )
        r = client.get(
            "/leaderboard",
            params={"period": "weekly"},
            headers={"Authorization": "Bearer mock-token"}
        )
        assert r.status_code == 200
        assert r.json()["period"] == "weekly"

    @respx.mock
    def test_leaderboard_limit_filter(self, client):
        one_entry = {**MOCK_LEADERBOARD, "entries": [MOCK_LEADERBOARD["entries"][0]]}
        respx.get(f"{BASE}/leaderboard").mock(
            return_value=httpx.Response(200, json=one_entry)
        )
        r = client.get(
            "/leaderboard",
            params={"limit": 1},
            headers={"Authorization": "Bearer mock-token"}
        )
        assert r.status_code == 200
        assert len(r.json()["entries"]) <= 1

    @respx.mock
    def test_leaderboard_game_id_filter(self, client):
        respx.get(f"{BASE}/leaderboard").mock(
            return_value=httpx.Response(200, json=MOCK_LEADERBOARD)
        )
        r = client.get(
            "/leaderboard",
            params={"gameId": TEST_GAME_ID},
            headers={"Authorization": "Bearer mock-token"}
        )
        assert r.status_code == 200
        assert r.json()["gameId"] == TEST_GAME_ID


# ============================================================
# REAL PHASE
# ============================================================

# class TestLeaderboardReal:
#     def test_get_leaderboard_success(self, authed_client):
#         r = authed_client.get("/leaderboard")
#         assert r.status_code == 200
#         body = r.json()
#         assert "entries" in body
#         assert isinstance(body["entries"], list)
#
#     def test_leaderboard_entry_shape(self, authed_client):
#         r = authed_client.get("/leaderboard")
#         entries = r.json()["entries"]
#         if entries:
#             e = entries[0]
#             assert "rank"     in e
#             assert "playerId" in e
#             assert "username" in e
#             assert "score"    in e
#
#     def test_leaderboard_no_token(self, client):
#         r = client.get("/leaderboard")
#         assert r.status_code == 401
#
#     def test_leaderboard_period_weekly(self, authed_client):
#         r = authed_client.get("/leaderboard", params={"period": "weekly"})
#         assert r.status_code == 200
#         assert r.json().get("period") == "weekly"
#
#     def test_leaderboard_limit_respected(self, authed_client):
#         r = authed_client.get("/leaderboard", params={"limit": 3})
#         assert r.status_code == 200
#         assert len(r.json()["entries"]) <= 3
#
#     def test_leaderboard_game_filter(self, authed_client):
#         r = authed_client.get("/leaderboard", params={"gameId": TEST_GAME_ID})
#         assert r.status_code == 200
#         assert r.json().get("gameId") == TEST_GAME_ID
```

---

## Running the Tests

```bash
# Install dependencies
pip install -r qa/requirements.txt

# Mock phase — all tests should pass immediately, no server needed
pytest qa/tests/api/ -v

# Real phase — point at live server, uncomment real-phase classes
BASE_URL=http://localhost:8080/v1 pytest qa/tests/api/ -v

# Full suite with report
pytest qa/tests/ -v --html=qa/report.html --self-contained-html
```

---

## Switching from Mock to Real — Checklist

When an endpoint goes live, do this for its test file:

- [ ] Delete or comment out the mock class
- [ ] Uncomment the real-phase class at the bottom of the file
- [ ] Confirm `BASE_URL` in `.env` points at the live server
- [ ] Run `pytest qa/tests/api/test_<name>.py -v` and verify green
- [ ] Commit — real-phase tests replace mock tests in `main`

---

## Open Items Blocking Real-Phase Tests

| # | Missing | Needed for |
|---|---|---|
| 1 | Seed player accounts (`qa_testuser`, `qa_testuser2`) with known passwords | All auth-dependent tests |
| 2 | Seed game with known `gameId` | `test_leaderboard.py`, `test_gifts.py` |
| 3 | `POST /scores` endpoint (not in spec) | Score submission tests |
| 4 | Gift accept / claim endpoints (not in spec) | Full gift lifecycle tests |
