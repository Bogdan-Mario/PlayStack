# Example API Test — Python + requests
# Install: pip install requests pytest
# Run:     pytest test_api_example.py -v

import requests

BASE_URL = "http://localhost:3000"  # update with your port


# ─── HELPER ───────────────────────────────────────────────────────────────────
def register_and_login(username, password):
    """Register a user and return the auth token."""
    requests.post(f"{BASE_URL}/auth/register", json={
        "username": username,
        "password": password
    })
    res = requests.post(f"{BASE_URL}/auth/login", json={
        "username": username,
        "password": password
    })
    return res.json().get("token")


# ─── TESTS ────────────────────────────────────────────────────────────────────
def test_register_success():
    """A new user can register."""
    res = requests.post(f"{BASE_URL}/auth/register", json={
        "username": "test_user_001",
        "password": "password123"
    })
    assert res.status_code in [200, 201], f"Expected 200/201, got {res.status_code}"


def test_login_success():
    """A registered user can log in."""
    register_and_login("test_user_002", "password123")
    res = requests.post(f"{BASE_URL}/auth/login", json={
        "username": "test_user_002",
        "password": "password123"
    })
    assert res.status_code == 200
    assert "token" in res.json(), "Token missing from login response"


def test_login_wrong_password():
    """Login with wrong password returns an error."""
    res = requests.post(f"{BASE_URL}/auth/login", json={
        "username": "test_user_002",
        "password": "wrongpassword"
    })
    assert res.status_code in [401, 403], f"Expected 401/403, got {res.status_code}"


# ─── WRITE YOUR TESTS BELOW ───────────────────────────────────────────────────
# Ideas:
# - Test that a gift cannot be sent without authentication
# - Test that a player cannot send an item they do not own
# - Test that the leaderboard returns real data, not empty
# - Test that a suspended account cannot log in
