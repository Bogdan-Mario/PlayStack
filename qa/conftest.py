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
TEST_GAME_ID = os.getenv("TEST_GAME_ID", "")


# ---------------------------------------------------------------------------
# HTTP client
# ---------------------------------------------------------------------------

@pytest.fixture(scope="session")
def client():
    """Unauthenticated client. Use for public endpoints and auth tests."""
    with httpx.Client(base_url=BASE_URL, timeout=10.0) as c:
        yield c


# ---------------------------------------------------------------------------
# Login once per player, derive both token and player_id from same response
# ---------------------------------------------------------------------------

@pytest.fixture(scope="session")
def _login_player1(client):
    r = client.post("/auth/login", json={"username": TEST_USER, "password": TEST_PASS})
    assert r.status_code == 200, f"Login failed for {TEST_USER}: {r.status_code} {r.text}"
    body = r.json()
    token = body.get("accessToken")
    pid   = body.get("player", {}).get("id")
    assert token, f"accessToken missing from login response: {body}"
    assert pid,   f"player.id missing from login response: {body}"
    return {"token": token, "player_id": pid}


@pytest.fixture(scope="session")
def _login_player2(client):
    r = client.post("/auth/login", json={"username": TEST_USER2, "password": TEST_PASS2})
    assert r.status_code == 200, f"Login failed for {TEST_USER2}: {r.status_code} {r.text}"
    body = r.json()
    token = body.get("accessToken")
    pid   = body.get("player", {}).get("id")
    assert token, f"accessToken missing from login response: {body}"
    assert pid,   f"player.id missing from login response: {body}"
    return {"token": token, "player_id": pid}


@pytest.fixture(scope="session")
def auth_token(_login_player1):
    return _login_player1["token"]


@pytest.fixture(scope="session")
def auth_token_2(_login_player2):
    return _login_player2["token"]


@pytest.fixture(scope="session")
def player_id(_login_player1):
    return _login_player1["player_id"]


@pytest.fixture(scope="session")
def player_id_2(_login_player2):
    return _login_player2["player_id"]


# ---------------------------------------------------------------------------
# Game ID — fetched dynamically from GET /games by finding "QA Test Game"
# Falls back to TEST_GAME_ID in .env if the named game is not found
# ---------------------------------------------------------------------------

@pytest.fixture(scope="session")
def game_id(auth_token):
    """
    Resolves the QA test game ID without hardcoding it.
    Looks for a game named 'QA Test Game' in GET /games.
    Falls back to TEST_GAME_ID env var if not found.
    Skips the test if neither is available.
    """
    with httpx.Client(base_url=BASE_URL, timeout=10.0) as c:
        r = c.get("/games", headers={"Authorization": f"Bearer {auth_token}"})
        if r.status_code == 200:
            items = r.json().get("items", [])
            for game in items:
                if game.get("name") == "QA Test Game":
                    return game["id"]
    if TEST_GAME_ID:
        return TEST_GAME_ID
    pytest.skip("No QA Test Game found in /games and TEST_GAME_ID not set in .env")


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
